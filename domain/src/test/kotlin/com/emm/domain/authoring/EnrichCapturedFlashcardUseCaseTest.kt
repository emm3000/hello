package com.emm.domain.authoring

import kotlinx.coroutines.flow.Flow
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardDetail
import com.emm.domain.flashcard.FlashcardEnrichmentRepository
import com.emm.domain.flashcard.FlashcardGenerationInput
import com.emm.domain.flashcard.FlashcardGenerationRepository
import com.emm.domain.flashcard.FlashcardInputType
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.GeneratedFlashcardContent
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.GenerationCreditsExhaustedException
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.time.SystemClock
import com.emm.domain.validation.DomainValidationException
import com.emm.domain.validation.IssueCode
import com.emm.domain.validation.ValidationIssue
import java.time.Instant
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EnrichCapturedFlashcardUseCaseTest {

    @Test
    fun `invoke saves the generated note with its example`() = runTest {
        val repository = PendingCardRepository()
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = NoteGenerationRepository(outcomes = listOf(Result.success(sampleWordNote()))),
        )

        useCase(FLASHCARD_ID)

        val applied: GeneratedFlashcardContent = repository.savedNotes.single()
        assertEquals(FLASHCARD_ID, applied.flashcardId)
        assertEquals("borrow", applied.word)
        assertEquals("pedir prestado", applied.translation)
        assertEquals(listOf("Can I borrow your pen?"), applied.examples.map { it.text })
    }

    @Test
    fun `invoke saves the prompt version of the generated note`() = runTest {
        val repository = PendingCardRepository()
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = NoteGenerationRepository(
                outcomes = listOf(Result.success(sampleWordNote().copy(promptVersion = 2))),
            ),
        )

        useCase(FLASHCARD_ID)

        assertEquals(listOf(2), repository.savedPromptVersions)
    }

    @Test
    fun `invoke saves prompt version zero when the generated note carries no version`() = runTest {
        val repository = PendingCardRepository()
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = NoteGenerationRepository(outcomes = listOf(Result.success(sampleWordNote()))),
        )

        useCase(FLASHCARD_ID)

        assertEquals(listOf(0), repository.savedPromptVersions)
    }

    @Test
    fun `invoke generates from the captured word`() = runTest {
        val generationRepository = NoteGenerationRepository(outcomes = listOf(Result.success(sampleWordNote())))
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = PendingCardRepository(),
            generationRepository = generationRepository,
        )

        useCase(FLASHCARD_ID)

        val input: FlashcardGenerationInput = requireNotNull(generationRepository.inputs.firstOrNull())
        assertEquals("borrow", input.userText)
        assertEquals(FlashcardInputType.Word, input.inputType)
    }

    @Test
    fun `invoke propagates the generation error without storing anything`() = runTest {
        val repository = PendingCardRepository()
        val generationRepository = NoteGenerationRepository(
            outcomes = listOf(Result.failure(IllegalStateException("boom"))),
        )
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = generationRepository,
        )

        assertFailsWith<IllegalStateException> { useCase(FLASHCARD_ID) }

        assertTrue(repository.savedNotes.isEmpty())
        assertEquals(1, generationRepository.inputs.size)
    }

    @Test
    fun `invoke propagates the credits error without storing anything`() = runTest {
        val repository = PendingCardRepository()
        val creditsError = GenerationCreditsExhaustedException(resetAt = Instant.EPOCH)
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = NoteGenerationRepository(outcomes = listOf(Result.failure(creditsError))),
        )

        assertFailsWith<GenerationCreditsExhaustedException> { useCase(FLASHCARD_ID) }

        assertTrue(repository.savedNotes.isEmpty())
    }

    @Test
    fun `invoke regenerates once when the first note fails validation and the second note is valid`() = runTest {
        val repository = PendingCardRepository()
        val invalidNote = sampleWordNote().copy(cards = emptyList())
        val generationRepository = NoteGenerationRepository(
            outcomes = listOf(Result.success(invalidNote), Result.success(sampleWordNote())),
        )
        val useCase: EnrichCapturedFlashcardUseCase = useCase(
            repository = repository,
            generationRepository = generationRepository,
        )

        useCase(FLASHCARD_ID)

        assertEquals(1, repository.savedNotes.size)
        assertEquals(2, generationRepository.inputs.size)
        assertTrue(generationRepository.inputs[0].previousIssues.isEmpty())
        val expectedIssues = ValidateGeneratedLearningNoteUseCase()(invalidNote).errors
        assertEquals(expectedIssues, generationRepository.inputs[1].previousIssues)
        assertEquals("borrow", generationRepository.inputs[1].userText)
    }

    @Test
    fun `invoke regenerates once when the repository throws a validation error and the second attempt succeeds`() =
        runTest {
            val repository = PendingCardRepository()
            val issues = listOf(ValidationIssue.Error(IssueCode.MissingUsagePattern, "usage_pattern"))
            val generationRepository = NoteGenerationRepository(
                outcomes = listOf(
                    Result.failure(DomainValidationException(issues)),
                    Result.success(sampleWordNote()),
                ),
            )
            val useCase: EnrichCapturedFlashcardUseCase = useCase(
                repository = repository,
                generationRepository = generationRepository,
            )

            useCase(FLASHCARD_ID)

            assertEquals(1, repository.savedNotes.size)
            assertEquals(2, generationRepository.inputs.size)
            assertEquals(issues, generationRepository.inputs[1].previousIssues)
        }

    @Test
    fun `invoke propagates the second validation error without storing anything when both attempts fail`() =
        runTest {
            val repository = PendingCardRepository()
            val invalidNote = sampleWordNote().copy(cards = emptyList())
            val generationRepository = NoteGenerationRepository(
                outcomes = listOf(Result.success(invalidNote), Result.success(invalidNote)),
            )
            val useCase: EnrichCapturedFlashcardUseCase = useCase(
                repository = repository,
                generationRepository = generationRepository,
            )

            assertFailsWith<DomainValidationException> { useCase(FLASHCARD_ID) }

            assertEquals(2, generationRepository.inputs.size)
            assertTrue(repository.savedNotes.isEmpty())
        }

    private fun useCase(
        repository: PendingCardRepository,
        generationRepository: FlashcardGenerationRepository,
    ): EnrichCapturedFlashcardUseCase {
        return EnrichCapturedFlashcardUseCase(
            flashcardRepository = repository,
            enrichmentRepository = repository,
            generationRepository = generationRepository,
            validateGeneratedLearningNoteUseCase = ValidateGeneratedLearningNoteUseCase(),
            generatedLearningNoteMapper = GeneratedLearningNoteMapper(),
        )
    }

    private companion object {
        val FLASHCARD_ID: FlashcardId = "flashcard-1".toFlashcardId()
    }
}

private class PendingCardRepository : FlashcardRepository, FlashcardEnrichmentRepository {

    val savedNotes: MutableList<GeneratedFlashcardContent> = mutableListOf()
    val savedPromptVersions: MutableList<Int> = mutableListOf()

    override suspend fun fetchById(id: FlashcardId): FlashcardDetail {
        val card: Flashcard = Flashcard.empty(SystemClock).copy(
            id = id,
            word = "borrow",
            enrichmentStatus = EnrichmentStatus.PENDING,
        )
        return FlashcardDetail(flashcard = card)
    }

    override suspend fun saveNoteIfStillPending(
        note: GeneratedFlashcardContent,
        promptVersion: Int,
        requestedWord: String,
    ): Boolean {
        savedNotes += note
        savedPromptVersions += promptVersion
        return true
    }

    override suspend fun markFailedIfStillPending(
        flashcardId: FlashcardId,
        failure: EnrichmentFailure,
    ): Boolean = throw UnsupportedOperationException()

    override suspend fun findIdsByStatus(status: EnrichmentStatus): List<FlashcardId> =
        throw UnsupportedOperationException()

    override suspend fun markPending(ids: List<FlashcardId>) = throw UnsupportedOperationException()
    override fun observeById(id: FlashcardId): Flow<FlashcardDetail?> = throw UnsupportedOperationException()
    override suspend fun create(input: CreateFlashcardInput): FlashcardId = throw UnsupportedOperationException()
    override suspend fun update(input: UpdateFlashcardInput) = throw UnsupportedOperationException()
    override suspend fun softDeleteFlashcard(flashcardId: FlashcardId): Long = throw UnsupportedOperationException()
    override suspend fun restoreFlashcard(flashcardId: FlashcardId, deletedAt: Long) =
        throw UnsupportedOperationException()

    override suspend fun upsertExamples(examples: List<Example>, flashcardId: FlashcardId) =
        throw UnsupportedOperationException()
}

private class NoteGenerationRepository(
    private val outcomes: List<Result<GeneratedLearningNote>>,
) : FlashcardGenerationRepository {

    val inputs: MutableList<FlashcardGenerationInput> = mutableListOf()
    private var callIndex: Int = 0

    override suspend fun generateLearningNote(input: FlashcardGenerationInput): GeneratedLearningNote {
        inputs += input
        val outcome = outcomes[callIndex]
        callIndex += 1
        return outcome.getOrThrow()
    }
}
