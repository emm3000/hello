package com.emm.data.flashcard

import com.emm.data.HelloDb
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.toFlashcardId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.util.UUID

internal fun HelloDb.insertReview(review: FsrsCard) {
    localFirstQueries.insertReviewProjectionFull(
        flashcardId = review.flashcardId.value,
        lastReviewedAt = review.lastReviewedAt,
        nextReviewAt = review.nextReviewAt,
        easeFactor = 2.5,
        interval = review.interval,
        repetitions = review.reps,
        lapses = review.lapses,
        sourceEventId = UUID.randomUUID().toString(),
        updatedAt = 8_000L,
        state = review.state.name,
        stability = review.stability,
        difficulty = review.difficulty,
        productionSince = review.productionSince,
    )
}

internal fun reviewWithDistinctValues(flashcardId: String): FsrsCard {
    return FsrsCard(
        flashcardId = flashcardId.toFlashcardId(),
        state = FsrsState.RELEARNING,
        stability = 6.5,
        difficulty = 7.5,
        lastReviewedAt = 1_000L,
        nextReviewAt = 2_000L,
        interval = 3L,
        reps = 4L,
        lapses = 5L,
        productionSince = 900L,
    )
}

internal fun assertNewAndDue(review: FsrsCard, readBetween: LongRange) {
    val expected = FsrsCard(
        flashcardId = "empty-flashcard".toFlashcardId(),
        state = FsrsState.NEW,
        stability = 0.0,
        difficulty = 0.0,
        lastReviewedAt = review.lastReviewedAt,
        nextReviewAt = review.lastReviewedAt,
        interval = 0L,
        reps = 0L,
        lapses = 0L,
        productionSince = null,
    )
    assertEquals(expected, review)
    assertTrue(review.nextReviewAt in readBetween)
}
