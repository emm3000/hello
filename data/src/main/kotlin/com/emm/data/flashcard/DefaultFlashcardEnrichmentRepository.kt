package com.emm.data.flashcard

import com.emm.data.Flashcard
import com.emm.data.FlashcardQueries
import com.emm.data.HelloDb
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.FlashcardEnrichmentRepository
import com.emm.domain.flashcard.GeneratedFlashcardContent
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toFlashcardId
import java.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@LocalFirstWrite
class DefaultFlashcardEnrichmentRepository(
    private val db: HelloDb,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) : FlashcardEnrichmentRepository {

    private val dao: FlashcardQueries = db.flashcardQueries

    override suspend fun findIdsByStatus(status: EnrichmentStatus): List<FlashcardId> =
        withContext(ioDispatcher) {
            dao.findIdsByEnrichmentStatus(status.name).executeAsList().map(String::toFlashcardId)
        }

    override suspend fun markPending(ids: List<FlashcardId>): Unit = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext
        dao.markPendingEnrichment(updatedAt = Instant.now().toEpochMilli(), ids = ids.map(FlashcardId::value))
    }

    override suspend fun saveNoteIfStillPending(
        note: GeneratedFlashcardContent,
        promptVersion: Int,
        requestedWord: String,
    ): Boolean = withContext(ioDispatcher) {
        val now: Long = Instant.now().toEpochMilli()
        val cardId: String = note.flashcardId.value

        db.transactionWithResult {
            dao.requireFlashcardNotDeleted(cardId)
            if (findPendingCard(cardId)?.word != requestedWord) return@transactionWithResult false

            dao.writeGeneratedContent(content = note, json = json, now = now)
            dao.setPromptVersion(promptVersion = promptVersion.toLong(), id = cardId)
            db.replaceExamples(examples = note.examples, flashcardId = cardId, now = now)
            dao.markEnriched(flashcardId = cardId, now = now)
            true
        }
    }

    override suspend fun markFailedIfStillPending(
        flashcardId: FlashcardId,
        failure: EnrichmentFailure,
    ): Boolean = withContext(ioDispatcher) {
        db.transactionWithResult {
            if (findPendingCard(flashcardId.value) == null) return@transactionWithResult false

            dao.setEnrichmentStatus(
                enrichmentStatus = EnrichmentStatus.FAILED.name,
                enrichmentFailureReason = failure.reason,
                enrichmentFailureCode = failure.cause.toWire(),
                updatedAt = Instant.now().toEpochMilli(),
                id = flashcardId.value,
            )
            true
        }
    }

    private fun findPendingCard(flashcardId: String): Flashcard? {
        val card: Flashcard = dao.findById(flashcardId).executeAsOneOrNull() ?: return null
        return card.takeIf { it.deletedAt == null && it.enrichmentStatus == EnrichmentStatus.PENDING.name }
    }
}
