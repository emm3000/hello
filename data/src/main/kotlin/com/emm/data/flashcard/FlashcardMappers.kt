package com.emm.data.flashcard

import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.toFlashcardId

typealias FlashcardEntity = com.emm.data.Flashcard
typealias ReviewProjectionEntity = com.emm.data.ReviewProjection

fun ReviewProjectionEntity.toDomainFromProjection() = FsrsCard(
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

fun List<ReviewProjectionEntity>.toDomainFromProjection() = map(ReviewProjectionEntity::toDomainFromProjection)
