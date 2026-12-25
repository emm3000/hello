package com.emm.domain.flashcard

import com.emm.domain.ids.DeckId
import com.emm.domain.study.StudyFlashcard
import com.emm.domain.study.StudySessionRepository
import com.emm.domain.time.Clock
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CountDueFlashcardsUseCaseTest {

    private val now = Instant.parse("2026-05-16T19:00:00Z")
    private val clock = Clock { now }

    @Test
    fun `returns count from repository at clock now`() = runTest {
        val repo = StubStudySessionRepository(dueCount = 7L)
        val useCase = CountDueFlashcardsUseCase(repo, clock)

        val result = useCase()

        assertEquals(7L, result)
        assertEquals(now.toEpochMilli(), repo.lastQueriedNow)
    }

    @Test
    fun `zero when nothing is due`() = runTest {
        val repo = StubStudySessionRepository(dueCount = 0L)
        val useCase = CountDueFlashcardsUseCase(repo, clock)

        assertEquals(0L, useCase())
    }
}

private class StubStudySessionRepository(private val dueCount: Long) : StudySessionRepository {
    var lastQueriedNow: Long = -1L
        private set

    override suspend fun sessionToday(deckId: DeckId): List<StudyFlashcard> = error("not used")
    override suspend fun sessionTodayAllDecks(): List<StudyFlashcard> = error("not used")
    override suspend fun countDueFlashcards(nowMillis: Long): Long {
        lastQueriedNow = nowMillis
        return dueCount
    }
}
