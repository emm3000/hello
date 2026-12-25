package com.emm.data.flashcard

import com.emm.data.FlashcardWithExamples
import com.emm.data.FlashcardsToReviewAllDecks
import com.emm.data.FlashcardsToReviewByDeck
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.time.SystemClock

internal fun mapFsrsCard(row: FlashcardsToReviewByDeck): FsrsCard {
    val columns = ReviewColumns(
        flashcardId = row.flashcardId,
        state = row.state,
        stability = row.stability,
        difficulty = row.difficulty,
        lastReviewedAt = row.lastReviewedAt,
        nextReviewAt = row.nextReviewAt,
        interval = row.interval,
        repetitions = row.repetitions,
        lapses = row.lapses,
        productionSince = row.productionSince,
    )
    return columns.toFsrsCard()
}

internal fun mapFsrsCard(row: FlashcardsToReviewAllDecks): FsrsCard {
    val columns = ReviewColumns(
        flashcardId = row.flashcardId,
        state = row.state,
        stability = row.stability,
        difficulty = row.difficulty,
        lastReviewedAt = row.lastReviewedAt,
        nextReviewAt = row.nextReviewAt,
        interval = row.interval,
        repetitions = row.repetitions,
        lapses = row.lapses,
        productionSince = row.productionSince,
    )
    return columns.toFsrsCard()
}

internal fun mapFsrsCard(row: FlashcardWithExamples): FsrsCard {
    val columns = ReviewColumns(
        flashcardId = row.flashcardId,
        state = row.state,
        stability = row.stability,
        difficulty = row.difficulty,
        lastReviewedAt = row.lastReviewedAt,
        nextReviewAt = row.nextReviewAt,
        interval = row.interval,
        repetitions = row.repetitions,
        lapses = row.lapses,
        productionSince = row.productionSince,
    )
    return columns.toFsrsCard()
}

private data class ReviewColumns(
    val flashcardId: String?,
    val state: String?,
    val stability: Double?,
    val difficulty: Double?,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?,
    val interval: Long?,
    val repetitions: Long?,
    val lapses: Long?,
    val productionSince: Long?,
)

// nextReviewAt is deliberately not stamped with "now": a never-reviewed card, or one whose
// stored nextReviewAt is already past, must keep surfacing as due, and the live clock would
// break the nextReviewAt >= lastReviewedAt invariant once real review data is read elsewhere.
private fun ReviewColumns.toFsrsCard(): FsrsCard {
    val hasMissingColumn: Boolean = listOf(
        flashcardId,
        state,
        stability,
        difficulty,
        lastReviewedAt,
        nextReviewAt,
        interval,
        repetitions,
        lapses,
    ).any { it == null }

    if (hasMissingColumn) return FsrsCard.new((flashcardId ?: "empty-flashcard").toFlashcardId(), SystemClock)

    return FsrsCard(
        flashcardId = checkNotNull(flashcardId).toFlashcardId(),
        state = enumValueOrDefault(checkNotNull(state), FsrsState.NEW),
        stability = checkNotNull(stability),
        difficulty = checkNotNull(difficulty),
        lastReviewedAt = checkNotNull(lastReviewedAt),
        nextReviewAt = checkNotNull(nextReviewAt),
        interval = checkNotNull(interval),
        reps = checkNotNull(repetitions),
        lapses = checkNotNull(lapses),
        productionSince = productionSince,
    )
}
