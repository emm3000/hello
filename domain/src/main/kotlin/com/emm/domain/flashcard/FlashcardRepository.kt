package com.emm.domain.flashcard

import com.emm.domain.ids.FlashcardId
import kotlinx.coroutines.flow.Flow

interface FlashcardRepository {
    suspend fun fetchById(id: FlashcardId): FlashcardDetail

    fun observeById(id: FlashcardId): Flow<FlashcardDetail?>

    suspend fun create(input: CreateFlashcardInput): FlashcardId

    suspend fun update(input: UpdateFlashcardInput)

    suspend fun softDeleteFlashcard(flashcardId: FlashcardId): Long

    suspend fun restoreFlashcard(flashcardId: FlashcardId, deletedAt: Long)

    suspend fun upsertExamples(examples: List<Example>, flashcardId: FlashcardId)
}
