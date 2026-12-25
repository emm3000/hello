package com.emm.data.flashcard

import com.emm.data.FlashcardWithExamples
import com.emm.data.FlashcardsToReviewAllDecks
import com.emm.data.FlashcardsToReviewByDeck
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.time.SystemClock

typealias ReviewProjectionEntity = com.emm.data.ReviewProjection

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

fun ReviewProjectionEntity.toDomainFromProjection(): FsrsCard = FsrsCard(
    flashcardId = flashcardId.toFlashcardId(),
    state = FsrsState.valueOf(state),
    stability = stability,
    difficulty = difficulty,
    lastReviewedAt = lastReviewedAt,
    nextReviewAt = nextReviewAt,
    interval = interval,
    reps = repetitions,
    lapses = lapses,
    productionSince = productionSince,
)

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

// A stored nextReviewAt is kept as it is, even when it is past, so an overdue card stays due.
// A card with no review gets the current time from FsrsCard.new, so it is due from the start.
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
