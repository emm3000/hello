package com.emm.data.flashcard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.ReviewEvent
import com.emm.data.ReviewProjection
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class DefaultFlashcardRepositoryRestoreTest {

    private lateinit var db: HelloDb
    private lateinit var subject: DefaultFlashcardRepository

    @Before
    fun setUp() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        subject = DefaultFlashcardRepository(
            db = db,
            json = Json,
            ioDispatcher = Dispatchers.IO,
        )
    }

    @Test
    fun `restoring a deleted card brings back its examples and its review history`() = runTest {
        val flashcardId: FlashcardId = createReviewedCard()
        val cardBefore: Flashcard = subject.fetchById(flashcardId).flashcard
        val eventsBefore: List<ReviewEvent> = reviewEventsOf(flashcardId)
        val projectionBefore: ReviewProjection? = reviewProjectionOf(flashcardId)

        val deletedAt: Long = subject.softDeleteFlashcard(flashcardId)
        assertNull(subject.observeById(flashcardId).first())
        subject.restoreFlashcard(flashcardId, deletedAt)

        val restored: Flashcard = subject.fetchById(flashcardId).flashcard
        assertEquals(2, restored.examples.size)
        assertEquals(cardBefore, restored)
        assertEquals(2, eventsBefore.size)
        assertEquals(eventsBefore, reviewEventsOf(flashcardId))
        assertEquals(NEXT_REVIEW_AT, projectionBefore?.nextReviewAt)
        assertEquals(projectionBefore, reviewProjectionOf(flashcardId))
    }

    private suspend fun createReviewedCard(): FlashcardId {
        db.deckQueries.insert(
            id = DECK_ID,
            name = "Test deck",
            description = null,
            createdAt = 0L,
            updatedAt = 0L,
            deletedAt = null,
        )
        val flashcardId: FlashcardId = subject.create(
            CreateFlashcardInput(
                deckId = DECK_ID.toDeckId(),
                word = "lantern",
                meaning = "a portable light",
                translation = "linterna",
                phonetic = "",
            ),
        )
        subject.upsertExamples(
            examples = listOf(
                Example(exampleId = "", text = "We lit a lantern.", translation = "", type = ""),
                Example(exampleId = "", text = "The lantern went out.", translation = "", type = ""),
            ),
            flashcardId = flashcardId,
        )
        insertReviewEvent(flashcardId, eventId = "event-1", reviewedAt = 1_000L)
        insertReviewEvent(flashcardId, eventId = "event-2", reviewedAt = 2_000L)
        insertReviewProjection(flashcardId, sourceEventId = "event-2")
        return flashcardId
    }

    private fun insertReviewEvent(flashcardId: FlashcardId, eventId: String, reviewedAt: Long) {
        db.localFirstQueries.insertReviewEvent(
            eventId = eventId,
            flashcardId = flashcardId.value,
            grade = "GOOD",
            reviewedAt = reviewedAt,
            nextReviewAt = NEXT_REVIEW_AT,
            easeFactor = 2.5,
            interval = 3L,
            repetitions = 1L,
            lapses = 0L,
            createdAt = reviewedAt,
            rating = 3L,
        )
    }

    private fun insertReviewProjection(flashcardId: FlashcardId, sourceEventId: String) {
        db.localFirstQueries.insertReviewProjectionFull(
            flashcardId = flashcardId.value,
            lastReviewedAt = 2_000L,
            nextReviewAt = NEXT_REVIEW_AT,
            easeFactor = 2.5,
            interval = 3L,
            repetitions = 2L,
            lapses = 0L,
            sourceEventId = sourceEventId,
            updatedAt = 2_000L,
            state = "REVIEW",
            stability = 4.2,
            difficulty = 5.1,
            productionSince = null,
        )
    }

    private fun reviewEventsOf(flashcardId: FlashcardId): List<ReviewEvent> =
        db.localFirstQueries.findReviewEventsByFlashcardId(flashcardId.value).executeAsList()

    private fun reviewProjectionOf(flashcardId: FlashcardId): ReviewProjection? =
        db.localFirstQueries.findReviewProjectionByFlashcardId(flashcardId.value).executeAsOneOrNull()

    private companion object {
        const val DECK_ID: String = "deck-1"
        const val NEXT_REVIEW_AT: Long = 9_000L
    }
}
