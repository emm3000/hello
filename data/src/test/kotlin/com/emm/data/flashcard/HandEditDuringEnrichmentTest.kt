package com.emm.data.flashcard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.domain.authoring.EnrichCapturedFlashcardUseCase
import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardGenerationInput
import com.emm.domain.flashcard.FlashcardGenerationRepository
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.flashcard.UpdateFlashcardUseCase
import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.generation.AmbiguousGenerationInputException
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.domain.generation.EvaluationMode
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.GeneratedNoteQualityCheck
import com.emm.domain.generation.GeneratedNoteQualityCode
import com.emm.domain.generation.GeneratedStudyCard
import com.emm.domain.generation.LearningDomain
import com.emm.domain.generation.LearningNoteType
import com.emm.domain.generation.LevelBand
import com.emm.domain.generation.PartOfSpeechTag
import com.emm.domain.generation.RegisterPreference
import com.emm.domain.generation.StudyCardType
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HandEditDuringEnrichmentTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var flashcards: DefaultFlashcardRepository
    private lateinit var enrichments: DefaultFlashcardEnrichmentRepository
    private val askedWords: MutableList<String> = mutableListOf()

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
        enrichments = DefaultFlashcardEnrichmentRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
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
    fun `a pending card completed by hand is never sent to the AI`() = runTest {
        capturePendingCard()
        saveEdit(translation = "tomar prestado", meaning = "to use for a while")

        enrich()

        assertCompletedByHand()
        assertEquals(emptyList<String>(), askedWords)
    }

    @Test
    fun `a card completed by hand while the AI answers keeps what the user wrote`() = runTest {
        capturePendingCard()

        enrich(
            answer = { word ->
                saveEdit(
                    translation = "tomar prestado",
                    meaning = "to use for a while",
                    examples = listOf(handWrittenExample()),
                )
                generatedNote(word)
            },
        )

        assertCompletedByHand()
        assertEquals(listOf(HAND_WRITTEN_EXAMPLE), storedCard().examples.map { it.text })
        assertEquals(0, storedCard().promptVersion)
    }

    @Test
    fun `a pending card whose word is corrected is prepared with the corrected word`() = runTest {
        capturePendingCard(word = "borow")
        saveEdit(word = "borrow")

        enrich()

        assertPreparedByTheAi()
        assertEquals(listOf("borrow"), askedWords)
    }

    @Test
    fun `a word corrected while the AI answers is prepared again with the corrected word`() = runTest {
        capturePendingCard(word = "borow")

        enrich(
            answer = { word ->
                if (word == "borow") saveEdit(word = "borrow")
                generatedNote(word)
            },
        )

        assertPreparedByTheAi()
        assertEquals(listOf("borow", "borrow"), askedWords)
    }

    @Test
    fun `a card completed by hand while the AI fails ends its work without an error`() = runTest {
        capturePendingCard()

        enrich(
            answer = {
                saveEdit(translation = "tomar prestado", meaning = "to use for a while")
                error("no connection")
            },
        )

        assertCompletedByHand()
        assertEquals(listOf("borrow"), askedWords)
    }

    @Test
    fun `a word corrected while the AI rejects the old one is prepared with the corrected word`() = runTest {
        capturePendingCard(word = "borow")

        enrich(
            answer = { word ->
                if (word == "borow") {
                    saveEdit(word = "borrow")
                    throw AmbiguousGenerationInputException("unknown word")
                }
                generatedNote(word)
            },
        )

        assertPreparedByTheAi()
        assertEquals(listOf("borow", "borrow"), askedWords)
    }

    @Test
    fun `a card completed by hand before its failure is stored is not marked failed`() = runTest {
        capturePendingCard()
        val enrichment: Result<Unit> = runCatching { enrich(answer = { error("no connection") }) }
        assertEquals("no connection", enrichment.exceptionOrNull()?.message)
        saveEdit(translation = "tomar prestado", meaning = "to use for a while")

        val failure = EnrichmentFailure(EnrichmentFailureCause.Technical, reason = null)
        val isMarkedFailed: Boolean = enrichments.markFailedIfStillPending(CARD_ID, failure)

        assertFalse(isMarkedFailed)
        assertCompletedByHand()
    }

    @Test
    fun `a generated note that cannot be stored whole leaves the card as it was`() = runTest {
        capturePendingCard()
        rejectNewExamples()

        val enrichment: Result<Unit> = runCatching { enrich() }

        assertTrue(enrichment.isFailure)
        assertEquals("", storedCard().translation)
        assertEquals(EnrichmentStatus.PENDING, storedCard().enrichmentStatus)
    }

    private suspend fun assertCompletedByHand() {
        val card: Flashcard = storedCard()
        assertEquals("tomar prestado", card.translation)
        assertEquals("to use for a while", card.meaning)
        assertEquals(EnrichmentStatus.ENRICHED, card.enrichmentStatus)
    }

    private suspend fun assertPreparedByTheAi() {
        val card: Flashcard = storedCard()
        assertEquals("borrow", card.word)
        assertEquals("pedir prestado", card.translation)
        assertEquals(EnrichmentStatus.ENRICHED, card.enrichmentStatus)
    }

    private fun handWrittenExample(): Example =
        Example(exampleId = "", text = HAND_WRITTEN_EXAMPLE, translation = "", type = "")

    private fun rejectNewExamples() {
        val trigger = "CREATE TRIGGER reject_examples BEFORE INSERT ON FlashcardExample " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private suspend fun capturePendingCard(word: String = "borrow") {
        flashcards.create(
            CreateFlashcardInput(
                id = CARD_ID,
                deckId = DECK_ID,
                word = word,
                meaning = "",
                translation = "",
                phonetic = "",
                enrichmentStatus = EnrichmentStatus.PENDING,
            ),
        )
    }

    private suspend fun saveEdit(
        word: String = "borrow",
        translation: String = "",
        meaning: String = "",
        examples: List<Example> = emptyList(),
    ) {
        UpdateFlashcardUseCase(flashcards)(
            UpdateFlashcardInput(
                flashcardId = CARD_ID,
                word = word,
                meaning = meaning,
                translation = translation,
                examples = examples,
            ),
        )
    }

    private suspend fun enrich(answer: suspend (word: String) -> GeneratedLearningNote = ::generatedNote) {
        val enrichCapturedFlashcard = EnrichCapturedFlashcardUseCase(
            flashcardRepository = flashcards,
            enrichmentRepository = enrichments,
            generationRepository = ScriptedGeneration(askedWords, answer),
            validateGeneratedLearningNoteUseCase = ValidateGeneratedLearningNoteUseCase(),
            generatedLearningNoteMapper = GeneratedLearningNoteMapper(),
        )
        enrichCapturedFlashcard(CARD_ID)
    }

    private suspend fun storedCard(): Flashcard = flashcards.fetchById(CARD_ID).flashcard

    private class ScriptedGeneration(
        private val askedWords: MutableList<String>,
        private val answer: suspend (word: String) -> GeneratedLearningNote,
    ) : FlashcardGenerationRepository {

        override suspend fun generateLearningNote(input: FlashcardGenerationInput): GeneratedLearningNote {
            askedWords += input.userText
            return answer(input.userText)
        }
    }

    private companion object {
        val DECK_ID: DeckId = "deck-1".toDeckId()
        val CARD_ID: FlashcardId = "card-1".toFlashcardId()
        const val HAND_WRITTEN_EXAMPLE: String = "I borrowed my sister's bike."

        fun generatedNote(word: String): GeneratedLearningNote = GeneratedLearningNote(
            noteId = "note-1",
            noteType = LearningNoteType.Word,
            expression = word.toExpression(),
            intendedMeaningEs = "pedir prestado".toIntendedMeaningEs(),
            simpleDefinitionEn = "to take something and return it later".toDefinitionEn(),
            partOfSpeech = PartOfSpeechTag.Verb,
            register = RegisterPreference.Neutral,
            levelBand = LevelBand.A1_A2,
            domain = LearningDomain.DailyLife,
            whyUseful = "Sirve para hablar de prestamos.",
            exampleSentence = "Can I $word your pen?",
            exampleTranslation = "Puedo pedirte prestado tu lapicero?",
            cards = listOf(
                studyCard(StudyCardType.Recognition, prompt = word, expectedAnswer = "pedir prestado"),
                studyCard(StudyCardType.Production, prompt = "pedir prestado", expectedAnswer = word),
            ),
            qualityChecks = GeneratedNoteQualityCode.entries.map { code ->
                GeneratedNoteQualityCheck(code = code, passed = true, message = "ok")
            },
            promptVersion = 2,
        )

        fun studyCard(type: StudyCardType, prompt: String, expectedAnswer: String): GeneratedStudyCard =
            GeneratedStudyCard(
                cardId = type.name,
                cardType = type,
                prompt = prompt,
                expectedAnswer = expectedAnswer,
                evaluationMode = EvaluationMode.FlexibleText,
            )
    }
}
