package com.emm.domain.study

import com.emm.domain.ids.DeckId

interface StudySessionRepository {
    suspend fun sessionToday(deckId: DeckId): List<StudyFlashcard>

    suspend fun sessionTodayAllDecks(): List<StudyFlashcard>
}
