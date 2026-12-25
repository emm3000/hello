package com.emm.domain.authoring

import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardEnrichmentRepository
import com.emm.domain.flashcard.FlashcardGenerationInput
import com.emm.domain.flashcard.FlashcardGenerationRepository
import com.emm.domain.flashcard.FlashcardInputType
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.ids.FlashcardId
import com.emm.domain.validation.DomainValidationException
import com.emm.domain.validation.requireValid
import kotlin.coroutines.cancellation.CancellationException

class EnrichCapturedFlashcardUseCase(
    private val flashcardRepository: FlashcardRepository,
    private val enrichmentRepository: FlashcardEnrichmentRepository,
    private val generationRepository: FlashcardGenerationRepository,
    private val validateGeneratedLearningNoteUseCase: ValidateGeneratedLearningNoteUseCase,
    private val generatedLearningNoteMapper: GeneratedLearningNoteMapper,
) {

    suspend operator fun invoke(flashcardId: FlashcardId) {
        val word: String = findPendingWord(flashcardId) ?: return
        val hasUserEditedCard: Boolean = !saveGeneratedNote(flashcardId, word)
        if (hasUserEditedCard) invoke(flashcardId)
    }

    private suspend fun findPendingWord(flashcardId: FlashcardId): String? {
        val card: Flashcard = flashcardRepository.fetchById(flashcardId).flashcard
        return card.word.takeIf { card.enrichmentStatus == EnrichmentStatus.PENDING }
    }

    private suspend fun saveGeneratedNote(flashcardId: FlashcardId, word: String): Boolean {
        val note: GeneratedLearningNote = generateUnlessEdited(flashcardId, word) ?: return false
        return enrichmentRepository.saveNoteIfStillPending(
            note = generatedLearningNoteMapper.toGeneratedFlashcardContent(flashcardId = flashcardId, note = note),
            promptVersion = note.promptVersion,
            requestedWord = word,
        )
    }

    // The caller gets null if the user edited the card while the AI was answering, and the error if not. Uncaught, an error about the old word would mark the corrected card as failed, and a card completed by hand would be tried again.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun generateUnlessEdited(flashcardId: FlashcardId, word: String): GeneratedLearningNote? {
        return try {
            generatedNote(word)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            if (findPendingWord(flashcardId) == word) throw error
            null
        }
    }

    private suspend fun generatedNote(word: String): GeneratedLearningNote {
        val input: FlashcardGenerationInput = generationInput(word)
        return try {
            generateValidated(input)
        } catch (firstError: DomainValidationException) {
            generateValidated(input.copy(previousIssues = firstError.issues))
        }
    }

    private suspend fun generateValidated(input: FlashcardGenerationInput): GeneratedLearningNote {
        val note: GeneratedLearningNote = generationRepository.generateLearningNote(input)
        validateGeneratedLearningNoteUseCase(note).requireValid()
        return note
    }

    private fun generationInput(word: String): FlashcardGenerationInput {
        return FlashcardGenerationInput(inputType = FlashcardInputType.Word, userText = word)
    }
}
