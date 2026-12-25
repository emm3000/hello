package com.emm.data.flashcard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.Flashcard
import com.emm.data.HelloDb
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Flashcard as DomainFlashcard
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

class DefaultFlashcardRepositoryUpdateTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var subject: DefaultFlashcardRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        subject = DefaultFlashcardRepository(
            db = db,
            json = Json,
            ioDispatcher = Dispatchers.IO,
        )
    }

    @Test
    fun `update accepts a blank meaning`() = runTest {
        val deckId: String = insertDeck()
        val cardId: String = insertFlashcard(deckId)

        subject.update(
            UpdateFlashcardInput(
                flashcardId = cardId.toFlashcardId(),
                word = "lantern",
                meaning = "",
                translation = "farol",
            ),
        )

        val updated = db.flashcardQueries.findById(cardId).executeAsOne()
        assertEquals("lantern", updated.word)
        assertEquals("", updated.meaning)
    }

    @Test
    fun `update leaves the captured input untouched`() = runTest {
        val deckId: String = insertDeck()
        val flashcardId: FlashcardId = subject.create(
            CreateFlashcardInput(
                deckId = deckId.toDeckId(),
                word = "lantenr",
                meaning = "",
                translation = "",
                phonetic = "",
                capturedInput = "lantenr",
            ),
        )

        subject.update(
            UpdateFlashcardInput(
                flashcardId = flashcardId,
                word = "lantern",
                meaning = "a portable light",
                translation = "farol",
            ),
        )

        val updated: Flashcard = db.flashcardQueries.findById(flashcardId.value).executeAsOne()
        assertEquals("lantern", updated.word)
        assertEquals("lantenr", updated.capturedInput)
    }

    @Test
    fun `a pending card saved with only a translation is complete and due in Study`() = runTest {
        val cardId: FlashcardId = createCard(EnrichmentStatus.PENDING)

        saveEdit(cardId, translation = "farol")

        assertEquals(EnrichmentStatus.ENRICHED, storedCard(cardId).enrichmentStatus)
        assertEquals(listOf(cardId), dueCards())
    }

    @Test
    fun `a pending card saved with only a meaning is complete and due in Study`() = runTest {
        val cardId: FlashcardId = createCard(EnrichmentStatus.PENDING)

        saveEdit(cardId, meaning = "a portable light")

        assertEquals(EnrichmentStatus.ENRICHED, storedCard(cardId).enrichmentStatus)
        assertEquals(listOf(cardId), dueCards())
    }

    @Test
    fun `a failed card saved with only a meaning is complete and carries no failure`() = runTest {
        val cardId: FlashcardId = createCard(EnrichmentStatus.FAILED)

        saveEdit(cardId, meaning = "a portable light")

        assertEquals(EnrichmentStatus.ENRICHED, storedCard(cardId).enrichmentStatus)
        assertNull(storedCard(cardId).enrichmentFailureCause)
    }

    @Test
    fun `a failed card saved with only a translation is complete and carries no failure`() = runTest {
        val cardId: FlashcardId = createCard(EnrichmentStatus.FAILED)

        saveEdit(cardId, translation = "farol")

        assertEquals(EnrichmentStatus.ENRICHED, storedCard(cardId).enrichmentStatus)
        assertNull(storedCard(cardId).enrichmentFailureCause)
    }

    @Test
    fun `an edit that leaves translation and meaning blank keeps the status of the card`() = runTest {
        EnrichmentStatus.entries.forEach { status ->
            val cardId: FlashcardId = createCard(status)

            saveEdit(cardId, translation = " ", meaning = " ")

            assertEquals(status, storedCard(cardId).enrichmentStatus)
        }
    }

    @Test
    fun `an edit whose card cannot be marked complete saves nothing`() = runTest {
        val cardId: FlashcardId = createCard(EnrichmentStatus.PENDING)
        rejectStatusChanges()

        val edit: Result<Unit> = runCatching { saveEdit(cardId, translation = "farol") }

        assertTrue(edit.isFailure)
        assertEquals("", storedCard(cardId).translation)
    }

    private suspend fun createCard(status: EnrichmentStatus): FlashcardId = subject.create(
        CreateFlashcardInput(
            deckId = insertDeck().toDeckId(),
            word = "lantern",
            meaning = "",
            translation = "",
            phonetic = "",
            enrichmentStatus = status,
        ),
    )

    private suspend fun saveEdit(cardId: FlashcardId, translation: String = "", meaning: String = "") {
        subject.update(
            UpdateFlashcardInput(
                flashcardId = cardId,
                word = "lantern",
                meaning = meaning,
                translation = translation,
            ),
        )
    }

    private suspend fun storedCard(cardId: FlashcardId): DomainFlashcard = subject.fetchById(cardId).flashcard

    private suspend fun dueCards(): List<FlashcardId> {
        val studySession = DefaultStudySessionRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
        return studySession.sessionTodayAllDecks().map { it.flashcardId }
    }

    private fun rejectStatusChanges() {
        val trigger = "CREATE TRIGGER reject_status BEFORE UPDATE OF enrichmentStatus ON Flashcard " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private fun insertDeck(): String {
        val id = UUID.randomUUID().toString()
        db.deckQueries.insert(
            id = id,
            name = "Test deck",
            description = null,
            createdAt = 0L,
            updatedAt = 0L,
            deletedAt = null,
        )
        return id
    }

    private fun insertFlashcard(deckId: String): String {
        val id = UUID.randomUUID().toString()
        db.flashcardQueries.create(
            id = id,
            deckId = deckId,
            word = "word",
            meaning = "meaning",
            translation = null,
            phonetic = null,
            partOfSpeech = null,
            type = null,
            note = null,
            register = null,
            levelBand = null,
            domain = null,
            lemma = null,
            whyUseful = null,
            usagePattern = null,
            irregularFormsJson = null,
            collocationsJson = null,
            commonMistake = null,
            confusableWithJson = null,
            clozeSentence = null,
            sourceContext = null,
            capturedInput = null,
            warningsJson = null,
            studyCardsJson = null,
            qualityChecksJson = null,
            enrichmentStatus = "FAILED",
            createdAt = 0L,
            updatedAt = 0L,
            deletedAt = null,
        )
        return id
    }
}
