package com.emm.data.deck

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.data.flashcard.DefaultStudySessionRepository
import com.emm.data.library.DefaultLibraryRepository
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.Example
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UndoCardAndDeckDeletesTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var decks: DefaultDeckRepository
    private lateinit var flashcards: DefaultFlashcardRepository
    private lateinit var library: DefaultLibraryRepository
    private lateinit var studySessions: DefaultStudySessionRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        db = HelloDb(driver)
        decks = DefaultDeckRepository(db, DefaultTagRepository(db))
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
        library = DefaultLibraryRepository(db = db, ioDispatcher = Dispatchers.IO)
        studySessions = DefaultStudySessionRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
    }

    @Test
    fun `a card undone after its deck was deleted stays out of Library and Study`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        decks.softDeleteDeck(DECK_ID)

        flashcards.restoreFlashcard(DELETED_CARD_ID, CARD_DELETED_AT)

        assertVisibleCards(emptySet())
        assertEquals(0, liveExampleCount(DELETED_CARD_ID))
    }

    @Test
    fun `undoing the card and then its deck brings back both, with their examples`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        val deckDeletedAt: Long = decks.softDeleteDeck(DECK_ID)

        flashcards.restoreFlashcard(DELETED_CARD_ID, CARD_DELETED_AT)
        decks.restoreDeck(DECK_ID, deckDeletedAt)

        assertVisibleCards(setOf(DELETED_CARD_ID, OTHER_CARD_ID))
        assertEquals(1, liveExampleCount(DELETED_CARD_ID))
        assertEquals(1, liveExampleCount(OTHER_CARD_ID))
    }

    @Test
    fun `undoing the deck and then the card brings back both, with their examples`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        val deckDeletedAt: Long = decks.softDeleteDeck(DECK_ID)

        decks.restoreDeck(DECK_ID, deckDeletedAt)
        flashcards.restoreFlashcard(DELETED_CARD_ID, CARD_DELETED_AT)

        assertVisibleCards(setOf(DELETED_CARD_ID, OTHER_CARD_ID))
        assertEquals(1, liveExampleCount(DELETED_CARD_ID))
        assertEquals(1, liveExampleCount(OTHER_CARD_ID))
    }

    @Test
    fun `undoing the deck leaves out a card deleted earlier and never undone`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        val deckDeletedAt: Long = decks.softDeleteDeck(DECK_ID)

        decks.restoreDeck(DECK_ID, deckDeletedAt)

        assertVisibleCards(setOf(OTHER_CARD_ID))
        assertEquals(0, liveExampleCount(DELETED_CARD_ID))
        assertEquals(1, liveExampleCount(OTHER_CARD_ID))
    }

    @Test
    fun `with neither delete undone no card is left`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()

        decks.softDeleteDeck(DECK_ID)

        assertVisibleCards(emptySet())
        assertEquals(0, liveExampleCount(DELETED_CARD_ID))
        assertEquals(0, liveExampleCount(OTHER_CARD_ID))
    }

    @Test
    fun `a failed card undo leaves the card and its examples as they were`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        val deckDeletedAt: Long = decks.softDeleteDeck(DECK_ID)
        rejectUpdatesOf(table = "Flashcard")

        val failure: Result<Unit> = runCatching { flashcards.restoreFlashcard(DELETED_CARD_ID, CARD_DELETED_AT) }
        acceptUpdates()
        decks.restoreDeck(DECK_ID, deckDeletedAt)

        assertTrue(failure.isFailure)
        assertVisibleCards(setOf(OTHER_CARD_ID))
        assertEquals(0, liveExampleCount(DELETED_CARD_ID))
    }

    @Test
    fun `a failed deck undo leaves the deck, its cards and their examples deleted`() = runTest {
        createDeckWithTwoCards()
        deleteCardBeforeItsDeck()
        val deckDeletedAt: Long = decks.softDeleteDeck(DECK_ID)
        flashcards.restoreFlashcard(DELETED_CARD_ID, CARD_DELETED_AT)
        rejectUpdatesOf(table = "Deck")

        val failure: Result<Unit> = runCatching { decks.restoreDeck(DECK_ID, deckDeletedAt) }

        assertTrue(failure.isFailure)
        assertNull(decks.fetchById(DECK_ID).first())
        assertVisibleCards(emptySet())
        assertEquals(0, liveExampleCount(DELETED_CARD_ID))
        assertEquals(0, liveExampleCount(OTHER_CARD_ID))
    }

    private suspend fun createDeckWithTwoCards() {
        decks.create(CreateDeckInput(name = "Travel", description = "", id = DECK_ID))
        createCard(DELETED_CARD_ID, word = "lantern")
        createCard(OTHER_CARD_ID, word = "borrow")
    }

    private suspend fun createCard(id: FlashcardId, word: String) {
        flashcards.create(
            CreateFlashcardInput(
                id = id,
                deckId = DECK_ID,
                word = word,
                meaning = "meaning of $word",
                translation = "",
                phonetic = "",
            ),
        )
        flashcards.upsertExamples(
            examples = listOf(Example(exampleId = "", text = "An example of $word.", translation = "", type = "")),
            flashcardId = id,
        )
    }

    // The repository stamps the current millisecond, which a fast test could share with the deck's delete.
    private fun deleteCardBeforeItsDeck() {
        db.flashcardQueries.softDelete(now = CARD_DELETED_AT, id = DELETED_CARD_ID.value)
        db.flashcardQueries.softDeleteExamplesByFlashcard(now = CARD_DELETED_AT, flashcardId = DELETED_CARD_ID.value)
    }

    private fun rejectUpdatesOf(table: String) {
        val trigger = "CREATE TRIGGER reject_updates BEFORE UPDATE ON $table BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private fun acceptUpdates() {
        driver.execute(identifier = null, sql = "DROP TRIGGER reject_updates", parameters = 0)
    }

    private suspend fun assertVisibleCards(expected: Set<FlashcardId>) {
        val inLibrary: List<FlashcardId> = library.observeLibrary().first().map { it.id }
        val dueInStudy: List<FlashcardId> = studySessions.sessionTodayAllDecks().map { it.flashcardId }
        val dueCount: Long = studySessions.countDueFlashcards(nowMillis = System.currentTimeMillis())

        assertEquals(expected, inLibrary.toSet())
        assertEquals(expected, dueInStudy.toSet())
        assertEquals(expected.size.toLong(), dueCount)
    }

    private fun liveExampleCount(id: FlashcardId): Int = db.flashcardExampleQueries
        .findByFlashcardId(id.value)
        .executeAsList()
        .count { it.deletedAt == null }

    private companion object {
        val DECK_ID: DeckId = "deck-1".toDeckId()
        val DELETED_CARD_ID: FlashcardId = "deleted-card".toFlashcardId()
        val OTHER_CARD_ID: FlashcardId = "other-card".toFlashcardId()
        const val CARD_DELETED_AT: Long = 1_700_000_000_000L
    }
}
