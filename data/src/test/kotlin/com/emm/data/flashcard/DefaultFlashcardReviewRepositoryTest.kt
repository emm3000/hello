package com.emm.data.flashcard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.ReviewEvent
import com.emm.data.ReviewProjection
import com.emm.data.deck.DefaultDeckRepository
import com.emm.data.deck.DefaultTagRepository
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.study.ReviewGrade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultFlashcardReviewRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var reviews: DefaultFlashcardReviewRepository

    @Before
    fun setUp() = runTest {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        driver.execute(identifier = null, sql = "PRAGMA foreign_keys = ON", parameters = 0)
        db = HelloDb(driver)
        reviews = DefaultFlashcardReviewRepository(db)
        createCard()
    }

    @Test
    fun `a first review creates the schedule and leaves one event`() = runTest {
        val before: Long = System.currentTimeMillis()
        reviews.update(FIRST_REVIEW, ReviewGrade.AGAIN)
        val after: Long = System.currentTimeMillis()

        val event: ReviewEvent = storedEvents().single()
        assertEquals(expectedEvent(FIRST_REVIEW, event, grade = "AGAIN", rating = 1L), event)
        assertTrue(event.createdAt in before..after)
        assertEquals(expectedSchedule(FIRST_REVIEW, source = event), storedSchedule())
    }

    @Test
    fun `a second review replaces every field of the schedule and leaves its own event`() = runTest {
        reviews.update(FIRST_REVIEW, ReviewGrade.AGAIN)
        val firstEvent: ReviewEvent = storedEvents().single()

        reviews.update(SECOND_REVIEW, ReviewGrade.EASY)

        val events: List<ReviewEvent> = storedEvents()
        val secondEvent: ReviewEvent = events.first()
        assertEquals(listOf(secondEvent, firstEvent), events)
        assertNotEquals(firstEvent.eventId, secondEvent.eventId)
        assertEquals(expectedEvent(SECOND_REVIEW, secondEvent, grade = "EASY", rating = 4L), secondEvent)
        assertEquals(expectedSchedule(SECOND_REVIEW, source = secondEvent), storedSchedule())
    }

    @Test
    fun `a first review whose schedule cannot be saved leaves no event and no schedule`() = runTest {
        rejectScheduleUpdates()

        val failure: Throwable? = runCatching { reviews.update(FIRST_REVIEW, ReviewGrade.AGAIN) }.exceptionOrNull()

        assertTrue(failure?.message.orEmpty().contains("rejected"))
        assertEquals(emptyList<ReviewEvent>(), storedEvents())
        assertNull(storedSchedule())
    }

    @Test
    fun `a second review whose schedule cannot be saved leaves the first one as it was`() = runTest {
        reviews.update(FIRST_REVIEW, ReviewGrade.AGAIN)
        val firstEvents: List<ReviewEvent> = storedEvents()
        val firstSchedule: ReviewProjection? = storedSchedule()
        rejectScheduleUpdates()

        val failure: Throwable? = runCatching { reviews.update(SECOND_REVIEW, ReviewGrade.EASY) }.exceptionOrNull()

        assertTrue(failure?.message.orEmpty().contains("rejected"))
        assertEquals(firstEvents, storedEvents())
        assertEquals(firstSchedule, storedSchedule())
    }

    private suspend fun createCard() {
        val deckId: DeckId = "deck-1".toDeckId()
        val decks = DefaultDeckRepository(db, DefaultTagRepository(db))
        val flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)

        decks.create(CreateDeckInput(id = deckId, name = "Travel", description = ""))
        flashcards.create(
            CreateFlashcardInput(
                id = CARD_ID.toFlashcardId(),
                deckId = deckId,
                word = "lantern",
                meaning = "a light you carry",
                translation = "",
                phonetic = "",
            ),
        )
    }

    private fun expectedEvent(review: FsrsCard, stored: ReviewEvent, grade: String, rating: Long): ReviewEvent {
        return ReviewEvent(
            eventId = stored.eventId,
            flashcardId = CARD_ID,
            grade = grade,
            reviewedAt = review.lastReviewedAt,
            nextReviewAt = review.nextReviewAt,
            easeFactor = 2.5,
            interval = review.interval,
            repetitions = review.reps,
            lapses = review.lapses,
            createdAt = stored.createdAt,
            rating = rating,
        )
    }

    private fun expectedSchedule(review: FsrsCard, source: ReviewEvent): ReviewProjection {
        return ReviewProjection(
            flashcardId = CARD_ID,
            lastReviewedAt = review.lastReviewedAt,
            nextReviewAt = review.nextReviewAt,
            easeFactor = 2.5,
            interval = review.interval,
            repetitions = review.reps,
            lapses = review.lapses,
            sourceEventId = source.eventId,
            updatedAt = source.createdAt,
            state = review.state.name,
            stability = review.stability,
            difficulty = review.difficulty,
            productionSince = review.productionSince,
        )
    }

    private fun rejectScheduleUpdates() {
        val trigger: String = "CREATE TRIGGER reject_schedule BEFORE UPDATE ON ReviewProjection " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private fun storedEvents(): List<ReviewEvent> = db.localFirstQueries
        .findReviewEventsByFlashcardId(CARD_ID)
        .executeAsList()

    private fun storedSchedule(): ReviewProjection? = db.localFirstQueries
        .findReviewProjectionByFlashcardId(CARD_ID)
        .executeAsOneOrNull()

    private companion object {
        const val CARD_ID: String = "card-1"
        val FIRST_REVIEW: FsrsCard = reviewWithDistinctValues(CARD_ID)
        val SECOND_REVIEW: FsrsCard = FsrsCard(
            flashcardId = CARD_ID.toFlashcardId(),
            state = FsrsState.REVIEW,
            stability = 16.5,
            difficulty = 8.5,
            lastReviewedAt = 11_000L,
            nextReviewAt = 12_000L,
            interval = 13L,
            reps = 14L,
            lapses = 15L,
            productionSince = 10_900L,
        )
    }
}
