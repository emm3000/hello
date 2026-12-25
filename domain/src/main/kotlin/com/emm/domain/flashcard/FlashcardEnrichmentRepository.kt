package com.emm.domain.flashcard

import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.ids.FlashcardId

interface FlashcardEnrichmentRepository {
    suspend fun findIdsByStatus(status: EnrichmentStatus): List<FlashcardId>

    suspend fun markPending(ids: List<FlashcardId>)

    suspend fun saveNoteIfStillPending(
        note: GeneratedFlashcardContent,
        promptVersion: Int,
        requestedWord: String,
    ): Boolean

    suspend fun markFailedIfStillPending(flashcardId: FlashcardId, failure: EnrichmentFailure): Boolean
}
