package com.emm.hello.enrichment

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.emm.domain.authoring.EnrichCapturedFlashcardUseCase
import com.emm.domain.flashcard.FlashcardEnrichmentRepository
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.validation.DomainValidationException
import com.emm.hello.analytics.ProductAnalytics
import com.emm.hello.analytics.ProductEvent
import com.emm.hello.logging.logError
import kotlin.coroutines.cancellation.CancellationException
import org.koin.core.context.GlobalContext

class FlashcardEnrichmentWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val rawFlashcardId: String = inputData.getString(KEY_FLASHCARD_ID) ?: return Result.failure()
        val flashcardId: FlashcardId = rawFlashcardId.toFlashcardId()

        val error: Throwable = enrich(flashcardId) ?: return Result.success()

        val canRetry: Boolean = EnrichmentRetryPolicy.shouldRetry(error) && runAttemptCount + 1 < MAX_ATTEMPTS
        return if (canRetry) Result.retry() else giveUp(flashcardId, error)
    }

    // The caller gets the error and decides: try later, or mark the card as failed. Uncaught, the card would never be marked as failed, and nothing would try it again until the app restarts.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun enrich(flashcardId: FlashcardId): Throwable? {
        val enrichCapturedFlashcard: EnrichCapturedFlashcardUseCase =
            GlobalContext.get().get<EnrichCapturedFlashcardUseCase>()

        return try {
            enrichCapturedFlashcard(flashcardId)
            null
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            logError(TAG, "enrich:error ${flashcardId.value} ${error.describe()}", error)
            error
        }
    }

    private fun Throwable.describe(): String {
        if (this !is DomainValidationException) return message.orEmpty()
        return issues.joinToString(prefix = "domain_validation_failed [", postfix = "]") { issue ->
            "${issue.code.value}@${issue.field}"
        }
    }

    private suspend fun giveUp(flashcardId: FlashcardId, error: Throwable): Result {
        val failure: EnrichmentFailure = EnrichmentFailures.of(error)
        val enrichmentRepository: FlashcardEnrichmentRepository = GlobalContext.get().get()
        val isMarkedFailed: Boolean = enrichmentRepository.markFailedIfStillPending(flashcardId, failure)
        if (!isMarkedFailed) return Result.success()

        GlobalContext.get().get<ProductAnalytics>().track(ProductEvent.EnrichmentFailed(failure.cause))
        logError(TAG, "enrich:abandoned ${flashcardId.value} attempt=${runAttemptCount + 1}")
        return Result.failure()
    }

    companion object {
        const val KEY_FLASHCARD_ID: String = "flashcardId"
        const val MAX_ATTEMPTS: Int = 3
    }
}

private const val TAG = "FlashcardEnrichmentWorker"
