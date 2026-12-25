package com.emm.domain.flashcard

import com.emm.domain.study.StudySessionRepository
import com.emm.domain.time.Clock

class CountDueFlashcardsUseCase(
    private val studySessionRepository: StudySessionRepository,
    private val clock: Clock,
) {

    suspend operator fun invoke(): Long {
        return studySessionRepository.countDueFlashcards(nowMillis = clock.now().toEpochMilli())
    }
}
