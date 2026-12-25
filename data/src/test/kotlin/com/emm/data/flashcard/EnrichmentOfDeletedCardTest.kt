package com.emm.data.flashcard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.domain.authoring.EnrichCapturedFlashcardUseCase
import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.authoring.MarkEnrichmentFailedUseCase
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardGenerationInput
import com.emm.domain.flashcard.FlashcardGenerationRepository
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EnrichmentOfDeletedCardTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var flashcards: DefaultFlashcardRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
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
    fun `a card deleted while the AI answers keeps its earlier example, and is enriched again after undo`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)
        var deletedAt = 0L

        val enrichment: Result<Unit> = runCatching {
            enrich(duringGeneration = { deletedAt = flashcards.softDeleteFlashcard(CARD_ID) })
        }
        assertEquals(emptyList<String>(), liveExamples())
        assertTrue(enrichment.exceptionOrNull() is IllegalStateException)

        flashcards.restoreFlashcard(CARD_ID, deletedAt)
        assertCard(EnrichmentStatus.PENDING, examples = listOf(EARLIER_EXAMPLE))
        assertEnrichedByNextAttempt()
    }

    @Test
    fun `a card deleted just before its examples are stored gains none, and is enriched again after undo`() = runTest {
        capturePendingCard()
        var deletedAt = 0L

        val enrichment: Result<Unit> = runCatching {
            enrich(beforeExamples = { deletedAt = flashcards.softDeleteFlashcard(CARD_ID) })
        }
        assertEquals(emptyList<String>(), liveExamples())
        assertTrue(enrichment.exceptionOrNull() is IllegalStateException)

        flashcards.restoreFlashcard(CARD_ID, deletedAt)
        assertCard(EnrichmentStatus.PENDING, examples = emptyList())
        assertEnrichedByNextAttempt()
    }

    @Test
    fun `a card deleted just before it is marked enriched comes back pending, and is enriched again`() = runTest {
        capturePendingCard()
        var deletedAt = 0L

        enrich(beforeStatus = { deletedAt = flashcards.softDeleteFlashcard(CARD_ID) })
        assertEquals(emptyList<String>(), liveExamples())

        flashcards.restoreFlashcard(CARD_ID, deletedAt)
        assertCard(EnrichmentStatus.PENDING, examples = listOf(GENERATED_EXAMPLE))
        assertEnrichedByNextAttempt()
    }

    @Test
    fun `an enrichment that fails on a deleted card leaves it pending, to be enriched after undo`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)
        val deletedAt: Long = flashcards.softDeleteFlashcard(CARD_ID)

        markEnrichmentFailed()
        assertEquals(emptyList<String>(), liveExamples())

        flashcards.restoreFlashcard(CARD_ID, deletedAt)
        assertCard(EnrichmentStatus.PENDING, examples = listOf(EARLIER_EXAMPLE))
        assertEnrichedByNextAttempt()
    }

    @Test
    fun `a delete undone while the AI answers ends enriched with one set of examples`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)

        enrich(duringGeneration = { deleteAndUndo() })

        assertCard(EnrichmentStatus.ENRICHED, examples = listOf(GENERATED_EXAMPLE))
    }

    @Test
    fun `a delete undone before the examples are stored ends enriched with one set of examples`() = runTest {
        capturePendingCard()

        enrich(beforeExamples = { deleteAndUndo() })

        assertCard(EnrichmentStatus.ENRICHED, examples = listOf(GENERATED_EXAMPLE))
    }

    @Test
    fun `a delete undone before the enrichment fails ends failed with the earlier example`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)
        deleteAndUndo()

        markEnrichmentFailed()

        assertCard(EnrichmentStatus.FAILED, examples = listOf(EARLIER_EXAMPLE))
    }

    @Test
    fun `examples stored for a deleted card do not come back with its own after undo`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)
        val deletedAt: Long = flashcards.softDeleteFlashcard(CARD_ID)

        val write: Result<Unit> = runCatching {
            flashcards.upsertExamples(listOf(example(GENERATED_EXAMPLE)), CARD_ID)
        }
        flashcards.restoreFlashcard(CARD_ID, deletedAt)

        assertEquals(listOf(EARLIER_EXAMPLE), liveExamples())
        assertTrue(write.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `examples that cannot be stored leave the earlier ones in place`() = runTest {
        capturePendingCard()
        flashcards.upsertExamples(listOf(example(EARLIER_EXAMPLE)), CARD_ID)
        rejectNewExamples()

        val write: Result<Unit> = runCatching {
            flashcards.upsertExamples(listOf(example(GENERATED_EXAMPLE)), CARD_ID)
        }

        assertTrue(write.isFailure)
        assertEquals(listOf(EARLIER_EXAMPLE), liveExamples())
    }

    private suspend fun assertCard(status: EnrichmentStatus, examples: List<String>) {
        val card: Flashcard = flashcards.fetchById(CARD_ID).flashcard
        assertEquals(status, card.enrichmentStatus)
        assertEquals(examples, card.examples.map { it.text })
    }

    private suspend fun assertEnrichedByNextAttempt() {
        val enrichments = DefaultFlashcardEnrichmentRepository(db = db, ioDispatcher = Dispatchers.IO)
        assertEquals(listOf(CARD_ID), enrichments.findIdsByStatus(EnrichmentStatus.PENDING))

        enrich()

        assertCard(EnrichmentStatus.ENRICHED, examples = listOf(GENERATED_EXAMPLE))
    }

    private suspend fun deleteAndUndo() {
        val deletedAt: Long = flashcards.softDeleteFlashcard(CARD_ID)
        flashcards.restoreFlashcard(CARD_ID, deletedAt)
    }

    private suspend fun markEnrichmentFailed() {
        val failure = EnrichmentFailure(EnrichmentFailureCause.Technical, reason = null)
        MarkEnrichmentFailedUseCase(flashcards)(CARD_ID, failure)
    }

    private fun rejectNewExamples() {
        val trigger = "CREATE TRIGGER reject_examples BEFORE INSERT ON FlashcardExample " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private fun example(text: String): Example = Example(exampleId = "", text = text, translation = "", type = "main")

    private suspend fun capturePendingCard() {
        flashcards.create(
            CreateFlashcardInput(
                id = CARD_ID,
                deckId = DECK_ID,
                word = "borrow",
                meaning = "",
                translation = "",
                phonetic = "",
                enrichmentStatus = EnrichmentStatus.PENDING,
            ),
        )
    }

    private suspend fun enrich(
        duringGeneration: suspend () -> Unit = {},
        beforeExamples: suspend () -> Unit = {},
        beforeStatus: suspend () -> Unit = {},
    ) {
        val enrichCapturedFlashcard = EnrichCapturedFlashcardUseCase(
            repository = InterruptedRepository(flashcards, beforeExamples, beforeStatus),
            generationRepository = InterruptedGeneration(duringGeneration),
            validateGeneratedLearningNoteUseCase = ValidateGeneratedLearningNoteUseCase(),
            generatedLearningNoteMapper = GeneratedLearningNoteMapper(),
        )
        enrichCapturedFlashcard(CARD_ID)
    }

    private fun liveExamples(): List<String> = db.flashcardExampleQueries
        .findByFlashcardId(CARD_ID.value)
        .executeAsList()
        .filter { it.deletedAt == null }
        .map { it.text }

    private class InterruptedRepository(
        private val repository: FlashcardRepository,
        private val beforeExamples: suspend () -> Unit,
        private val beforeStatus: suspend () -> Unit,
    ) : FlashcardRepository by repository {

        override suspend fun upsertExamples(examples: List<Example>, flashcardId: FlashcardId) {
            beforeExamples()
            repository.upsertExamples(examples, flashcardId)
        }

        override suspend fun updateEnrichmentStatus(
            flashcardId: FlashcardId,
            status: EnrichmentStatus,
            failure: EnrichmentFailure?,
        ) {
            beforeStatus()
            repository.updateEnrichmentStatus(flashcardId, status, failure)
        }
    }

    private class InterruptedGeneration(
        private val duringGeneration: suspend () -> Unit,
    ) : FlashcardGenerationRepository {

        override suspend fun generateLearningNote(input: FlashcardGenerationInput): GeneratedLearningNote {
            duringGeneration()
            return borrowNote()
        }
    }

    private companion object {
        val DECK_ID: DeckId = "deck-1".toDeckId()
        val CARD_ID: FlashcardId = "card-1".toFlashcardId()
        const val EARLIER_EXAMPLE: String = "May I borrow this?"
        const val GENERATED_EXAMPLE: String = "Can I borrow your pen?"

        fun borrowNote(): GeneratedLearningNote = GeneratedLearningNote(
            noteId = "note-1",
            noteType = LearningNoteType.Word,
            expression = "borrow".toExpression(),
            intendedMeaningEs = "pedir prestado".toIntendedMeaningEs(),
            simpleDefinitionEn = "to take something and return it later".toDefinitionEn(),
            partOfSpeech = PartOfSpeechTag.Verb,
            register = RegisterPreference.Neutral,
            levelBand = LevelBand.A1_A2,
            domain = LearningDomain.DailyLife,
            whyUseful = "Sirve para hablar de prestamos.",
            exampleSentence = GENERATED_EXAMPLE,
            exampleTranslation = "Puedo pedirte prestado tu lapicero?",
            cards = listOf(
                studyCard(StudyCardType.Recognition, prompt = "borrow", expectedAnswer = "pedir prestado"),
                studyCard(StudyCardType.Production, prompt = "pedir prestado", expectedAnswer = "borrow"),
            ),
            qualityChecks = GeneratedNoteQualityCode.entries.map { code ->
                GeneratedNoteQualityCheck(code = code, passed = true, message = "ok")
            },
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
