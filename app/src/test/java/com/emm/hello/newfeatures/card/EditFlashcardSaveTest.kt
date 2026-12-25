package com.emm.hello.newfeatures.card

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.Flashcard
import com.emm.data.FlashcardExample
import com.emm.data.HelloDb
import com.emm.data.flashcard.DefaultFlashcardEnrichmentRepository
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.FlashcardDetail
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.GeneratedFlashcardContent
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.flashcard.UpdateFlashcardUseCase
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.hello.MainDispatcherRule
import com.emm.hello.newfeatures.shared.UndoEventHolder
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EditFlashcardSaveTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var flashcards: DefaultFlashcardRepository
    private lateinit var enrichments: DefaultFlashcardEnrichmentRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.Unconfined)
        enrichments = DefaultFlashcardEnrichmentRepository(db = db, json = Json, ioDispatcher = Dispatchers.Unconfined)
        db.deckQueries.insert(
            id = DECK_ID.value,
            name = "Travel",
            description = null,
            createdAt = 0L,
            updatedAt = 0L,
            deletedAt = null,
        )
    }

    @Test
    fun `an edit of only the translation changes nothing else on the card or its examples`() = runTest {
        createCompleteCard()
        val cardBefore: Flashcard = storedCard()
        val examplesBefore: List<FlashcardExample> = storedExamples()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val cardAfter: Flashcard = storedCard()
        assertThat(cardAfter)
            .isEqualTo(cardBefore.copy(translation = "tomar prestado", updatedAt = cardAfter.updatedAt))
        assertThat(storedExamples()).isEqualTo(examplesBefore)
    }

    @Test
    fun `a translation typed while the AI finishes keeps the rest of what the AI wrote`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        val preparedCard: Flashcard = storedCard()
        val preparedExamples: List<FlashcardExample> = storedExamples()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val cardAfter: Flashcard = storedCard()
        assertThat(cardAfter)
            .isEqualTo(preparedCard.copy(translation = "tomar prestado", updatedAt = cardAfter.updatedAt))
        assertThat(storedExamples()).isEqualTo(preparedExamples)
    }

    @Test
    fun `a form saved untouched after the AI finishes keeps everything the AI wrote`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        val preparedCard: Flashcard = storedCard()
        val preparedExamples: List<FlashcardExample> = storedExamples()
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard()).isEqualTo(preparedCard.copy(updatedAt = storedCard().updatedAt))
        assertThat(storedExamples()).isEqualTo(preparedExamples)
    }

    @Test
    fun `a sentence typed while the AI finishes is stored with a blank translation`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        val preparedExample: FlashcardExample = storedExamples().single()
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged("I borrowed a bike."))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val example: FlashcardExample = storedExamples().single()
        assertThat(example).isEqualTo(
            preparedExample.copy(text = "I borrowed a bike.", translation = "", updatedAt = example.updatedAt),
        )
        assertThat(storedCard().meaning).isEqualTo(GENERATED_NOTE.meaning)
    }

    @Test
    fun `an example translation typed while the AI finishes keeps the AI's sentence`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        val preparedExample: FlashcardExample = storedExamples().single()
        form.onIntent(EditFlashcardUiIntent.ExampleTranslationChanged("Me prestas tu lapicero?"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val example: FlashcardExample = storedExamples().single()
        assertThat(example)
            .isEqualTo(preparedExample.copy(translation = "Me prestas tu lapicero?", updatedAt = example.updatedAt))
    }

    @Test
    fun `a sentence changed after the AI replaced the example keeps the translation the form shows`() = runTest {
        createPendingCard()
        val earlierExample = UpdateFlashcardInput(
            flashcardId = CARD_ID,
            exampleText = "I borrowed a car.",
            exampleTranslation = "Me prestaron algo.",
        )
        flashcards.update(earlierExample)

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged("I borrowed a bike."))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val example: FlashcardExample = storedExamples().single { it.deletedAt == null }
        assertThat(example.text).isEqualTo("I borrowed a bike.")
        assertThat(example.translation).isEqualTo("Me prestaron algo.")
    }

    @Test
    fun `a sentence cleared after the AI replaced the example leaves no orphan translation`() = runTest {
        createPendingCard()
        flashcards.update(UpdateFlashcardInput(flashcardId = CARD_ID, exampleText = "I borrowed a car."))

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged(""))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedExamples().filter { it.deletedAt == null }).isEmpty()
    }

    @Test
    fun `an edit of the first sentence keeps its translation and leaves the second example untouched`() = runTest {
        createCompleteCard()
        val (first: FlashcardExample, second: FlashcardExample) = storedExamples()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged("I borrowed a bike."))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val updatedAt: Long = storedExamples().first().updatedAt
        assertThat(storedExamples())
            .containsExactly(first.copy(text = "I borrowed a bike.", updatedAt = updatedAt), second)
            .inOrder()
    }

    @Test
    fun `a failed card whose word is corrected stays failed`() = runTest {
        createPendingCard(word = "borow", translation = "prestar")
        val failure = EnrichmentFailure(EnrichmentFailureCause.Technical, reason = null)
        enrichments.markFailedIfStillPending(CARD_ID, failure)

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.WordChanged("borrow"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard().word).isEqualTo("borrow")
        assertThat(storedCard().enrichmentStatus).isEqualTo(EnrichmentStatus.FAILED.name)
    }

    @Test
    fun `a word corrected after the AI finished keeps the rest of what the AI wrote`() = runTest {
        createPendingCard(translation = "prestar")

        val form: EditFlashcardViewModel = openForm()
        saveGeneratedNote()
        val preparedCard: Flashcard = storedCard()
        form.onIntent(EditFlashcardUiIntent.WordChanged("borrow from"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val cardAfter: Flashcard = storedCard()
        assertThat(cardAfter).isEqualTo(preparedCard.copy(word = "borrow from", updatedAt = cardAfter.updatedAt))
    }

    @Test
    fun `a translation typed while the AI fails completes the card and clears its failure`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        val failure = EnrichmentFailure(EnrichmentFailureCause.Technical, reason = null)
        enrichments.markFailedIfStillPending(CARD_ID, failure)
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard().enrichmentStatus).isEqualTo(EnrichmentStatus.ENRICHED.name)
        assertThat(storedCard().enrichmentFailureCode).isNull()
    }

    @Test
    fun `a card completed from the form is not written by an answer that arrives later`() = runTest {
        createPendingCard()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.Submit)
        val completedCard: Flashcard = storedCard()
        val isSaved: Boolean = saveNoteIfStillPending()

        assertThat(isSaved).isFalse()
        assertThat(storedCard()).isEqualTo(completedCard)
    }

    @Test
    fun `a suggested word corrected with its translation untouched is prepared again by the AI`() = runTest {
        createPendingCard(word = "borow", translation = "prestar")

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.WordChanged("borrow"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard().enrichmentStatus).isEqualTo(EnrichmentStatus.PENDING.name)
        assertThat(storedCard().translation).isEqualTo("prestar")
        assertThat(saveNoteIfStillPending(requestedWord = "borow")).isFalse()
        assertThat(saveNoteIfStillPending(requestedWord = "borrow")).isTrue()
    }

    @Test
    fun `a suggested word given a meaning is complete and keeps its translation`() = runTest {
        createPendingCard(translation = "prestar")

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.MeaningChanged("to use for a while"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard().enrichmentStatus).isEqualTo(EnrichmentStatus.ENRICHED.name)
        assertThat(storedCard().translation).isEqualTo("prestar")
    }

    @Test
    fun `a suggested word whose translation is cleared stays pending`() = runTest {
        createPendingCard(translation = "prestar")

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged(""))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard().enrichmentStatus).isEqualTo(EnrichmentStatus.PENDING.name)
        assertThat(storedCard().translation).isEmpty()
    }

    @Test
    fun `clearing fields blanks them and leaves the others`() = runTest {
        createCompleteCard()
        val cardBefore: Flashcard = storedCard()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.MeaningChanged(""))
        form.onIntent(EditFlashcardUiIntent.PhoneticChanged(""))
        form.onIntent(EditFlashcardUiIntent.PartOfSpeechChanged(""))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val cardAfter: Flashcard = storedCard()
        assertThat(cardAfter).isEqualTo(
            cardBefore.copy(meaning = "", phonetic = "", partOfSpeech = "", updatedAt = cardAfter.updatedAt),
        )
    }

    @Test
    fun `clearing both example fields removes that example and keeps the next one`() = runTest {
        createCompleteCard()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged(""))
        form.onIntent(EditFlashcardUiIntent.ExampleTranslationChanged(""))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(liveExampleTexts()).containsExactly(SECOND_EXAMPLE)
    }

    @Test
    fun `clearing only the example translation keeps its sentence`() = runTest {
        createCompleteCard()

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.ExampleTranslationChanged(""))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedExamples().first().translation).isEmpty()
        assertThat(liveExampleTexts()).containsExactly(GENERATED_NOTE.examples.single().text, SECOND_EXAMPLE).inOrder()
    }

    @Test
    fun `an edit whose example cannot be stored saves nothing and can be saved again`() = runTest {
        createPendingCard()
        val cardBefore: Flashcard = storedCard()
        execute("CREATE TRIGGER reject BEFORE INSERT ON FlashcardExample BEGIN SELECT RAISE(ABORT, 'rejected'); END")

        val form: EditFlashcardViewModel = openForm()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.ExampleTextChanged("I borrowed a bike."))
        form.onIntent(EditFlashcardUiIntent.Submit)
        assertThat(storedCard()).isEqualTo(cardBefore)

        execute("DROP TRIGGER reject")
        form.onIntent(EditFlashcardUiIntent.Submit)
        assertThat(storedCard().translation).isEqualTo("tomar prestado")
        assertThat(liveExampleTexts()).containsExactly("I borrowed a bike.")
    }

    @Test
    fun `a card deleted while the form was open is not changed by the save`() = runTest {
        createCompleteCard()

        val form: EditFlashcardViewModel = openForm()
        flashcards.softDeleteFlashcard(CARD_ID)
        val deletedCard: Flashcard = storedCard()
        form.onIntent(EditFlashcardUiIntent.TranslationChanged("tomar prestado"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        assertThat(storedCard()).isEqualTo(deletedCard)
    }

    @Test
    fun `a form whose card could not be read writes only what was typed`() = runTest {
        createCompleteCard()
        val cardBefore: Flashcard = storedCard()
        val examplesBefore: List<FlashcardExample> = storedExamples()

        val form: EditFlashcardViewModel = openForm(UnreadableFlashcards(flashcards))
        form.onIntent(EditFlashcardUiIntent.WordChanged("borrow from"))
        form.onIntent(EditFlashcardUiIntent.Submit)

        val cardAfter: Flashcard = storedCard()
        assertThat(cardAfter).isEqualTo(cardBefore.copy(word = "borrow from", updatedAt = cardAfter.updatedAt))
        assertThat(storedExamples()).isEqualTo(examplesBefore)
    }

    private fun openForm(repository: FlashcardRepository = flashcards): EditFlashcardViewModel = EditFlashcardViewModel(
        flashcardId = CARD_ID.value,
        flashcardRepository = repository,
        updateFlashcardUseCase = UpdateFlashcardUseCase(repository),
        undoEventHolder = UndoEventHolder(),
    )

    private suspend fun createPendingCard(word: String = "borrow", translation: String = "") {
        flashcards.create(
            CreateFlashcardInput(
                id = CARD_ID,
                deckId = DECK_ID,
                word = word,
                meaning = "",
                translation = translation,
                phonetic = "",
                capturedInput = word,
                enrichmentStatus = EnrichmentStatus.PENDING,
            ),
        )
    }

    private suspend fun createCompleteCard() {
        createPendingCard()
        saveGeneratedNote()
        db.flashcardExampleQueries.insert(
            id = "second-example",
            flashcardId = CARD_ID.value,
            text = SECOND_EXAMPLE,
            translation = "Ella tomo prestado mi paraguas.",
            type = "usage",
            createdAt = 1L,
            updatedAt = 1L,
            deletedAt = null,
        )
    }

    private suspend fun saveGeneratedNote() {
        assertThat(saveNoteIfStillPending()).isTrue()
    }

    private suspend fun saveNoteIfStillPending(requestedWord: String = "borrow"): Boolean =
        enrichments.saveNoteIfStillPending(note = GENERATED_NOTE, promptVersion = 2, requestedWord = requestedWord)

    private fun storedCard(): Flashcard = db.flashcardQueries.findById(CARD_ID.value).executeAsOne()

    private fun storedExamples(): List<FlashcardExample> =
        db.flashcardExampleQueries.findByFlashcardId(CARD_ID.value).executeAsList()

    private fun liveExampleTexts(): List<String> = storedExamples().filter { it.deletedAt == null }.map { it.text }

    private fun execute(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }

    private class UnreadableFlashcards(
        private val repository: FlashcardRepository,
    ) : FlashcardRepository by repository {

        override suspend fun fetchById(id: FlashcardId): FlashcardDetail = error("unreadable card")
    }

    private companion object {
        val DECK_ID: DeckId = "deck-1".toDeckId()
        val CARD_ID: FlashcardId = "card-1".toFlashcardId()
        const val SECOND_EXAMPLE: String = "She borrowed my umbrella."

        val GENERATED_NOTE = GeneratedFlashcardContent(
            flashcardId = CARD_ID,
            word = "borrow",
            meaning = "to take something and return it later",
            translation = "pedir prestado",
            phonetic = "/ˈbɒrəʊ/",
            partOfSpeech = "Verb",
            noteType = "Word",
            noteSummary = "Sirve para hablar de prestamos.",
            register = "Neutral",
            levelBand = "A1_A2",
            learningDomain = "DailyLife",
            lemma = "borrow",
            whyUseful = "Sirve para hablar de prestamos.",
            usagePattern = "borrow something from someone",
            irregularForms = listOf("borrowed"),
            collocations = listOf("borrow money"),
            commonMistake = "borrow no es prestar",
            confusableWith = listOf("lend"),
            clozeSentence = "Can I ___ your pen?",
            sourceContext = "At school",
            warnings = listOf("Check the preposition"),
            examples = listOf(
                Example(
                    exampleId = "",
                    text = "Can I borrow your pen?",
                    translation = "Puedo pedirte prestado tu lapicero?",
                    type = "main",
                ),
            ),
        )
    }
}
