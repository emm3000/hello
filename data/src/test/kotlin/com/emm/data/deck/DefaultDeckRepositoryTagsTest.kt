package com.emm.data.deck

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.DeckTag
import com.emm.data.HelloDb
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.deck.UpdateDeckInput
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toDeckId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultDeckRepositoryTagsTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: HelloDb
    private lateinit var decks: DefaultDeckRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        HelloDb.Schema.create(driver)
        driver.execute(identifier = null, sql = "PRAGMA foreign_keys = ON", parameters = 0)
        db = HelloDb(driver)
        decks = DefaultDeckRepository(db, DefaultTagRepository(db))
    }

    @Test
    fun `editing a deck saves its new name and description`() = runTest {
        insertDeck(EDITED_DECK, tags = listOf("travel"))

        decks.update(
            UpdateDeckInput(
                deckId = EDITED_DECK,
                name = "Airport",
                description = "Words for the gate",
                tags = listOf("travel"),
            ),
        )

        val edited: Deck = checkNotNull(decks.fetchById(EDITED_DECK).first())
        assertEquals("Airport", edited.name)
        assertEquals("Words for the gate", edited.description)
    }

    @Test
    fun `editing a deck keeps a tag it already had, with the date it was added`() = runTest {
        insertDeck(EDITED_DECK, tags = listOf("travel"))

        editTags("travel")

        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
        assertEquals(listOf(STORED_AT), tagLinks().map { it.createdAt })
    }

    @Test
    fun `editing a deck adds a tag that did not exist and keeps the old one`() = runTest {
        insertDeck(EDITED_DECK, tags = listOf("travel"))

        editTags("travel", "work")

        assertEquals(listOf("travel", "work"), tagsOf(EDITED_DECK))
    }

    @Test
    fun `editing a deck adds a tag another deck has without duplicating it`() = runTest {
        insertDeck(OTHER_DECK, tags = listOf("work"))
        insertDeck(EDITED_DECK, tags = emptyList())

        editTags("work")

        assertEquals(listOf("work"), tagsOf(EDITED_DECK))
        assertEquals(listOf("work"), tagsOf(OTHER_DECK))
        assertEquals(listOf("work"), storedTagNames())
    }

    @Test
    fun `editing a deck removes one tag from that deck only`() = runTest {
        insertDeck(OTHER_DECK, tags = listOf("travel", "work"))
        insertDeck(EDITED_DECK, tags = listOf("travel", "work"))

        editTags("travel")

        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
        assertEquals(listOf("travel", "work"), tagsOf(OTHER_DECK))
    }

    @Test
    fun `editing a deck removes all its tags from that deck only`() = runTest {
        insertDeck(OTHER_DECK, tags = listOf("travel", "work"))
        insertDeck(EDITED_DECK, tags = listOf("travel", "work"))

        editTags()

        assertEquals(emptyList<String>(), tagsOf(EDITED_DECK))
        assertEquals(listOf("travel", "work"), tagsOf(OTHER_DECK))
    }

    @Test
    fun `editing a deck saves a tag in lowercase and without outer spaces`() = runTest {
        insertDeck(EDITED_DECK, tags = emptyList())

        editTags(" Travel ")

        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
        assertEquals(listOf("travel"), storedTagNames())
    }

    @Test
    fun `editing a missing deck is rejected and writes nothing`() = runTest {
        val failure: Throwable? = runCatching { editTags("travel") }.exceptionOrNull()

        assertTrue(failure is NoSuchElementException)
        assertNull(db.deckQueries.findById(EDITED_DECK.value).executeAsOneOrNull())
        assertEquals(emptyList<String>(), storedTagNames())
        assertEquals(emptyList<DeckTag>(), tagLinks())
    }

    @Test
    fun `editing a deleted deck is rejected and writes nothing`() = runTest {
        insertDeck(EDITED_DECK, tags = listOf("travel"))
        db.deckQueries.softDelete(now = DELETED_AT, id = EDITED_DECK.value)
        val deletedDeck: DeckEntity = db.deckQueries.findById(EDITED_DECK.value).executeAsOne()

        val failure: Throwable? = runCatching { editTags("work") }.exceptionOrNull()

        assertTrue(failure is NoSuchElementException)
        assertEquals(deletedDeck, db.deckQueries.findById(EDITED_DECK.value).executeAsOne())
        assertEquals(listOf("travel"), storedTagNames())
        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
    }

    @Test
    fun `an edit that fails while adding a tag leaves the deck and its tags as they were`() = runTest {
        insertDeck(EDITED_DECK, tags = listOf("travel"))
        val storedDeck: DeckEntity = db.deckQueries.findById(EDITED_DECK.value).executeAsOne()
        rejectNewTagLinks()

        val failure: Throwable? = runCatching { editTags("work") }.exceptionOrNull()

        assertTrue(failure?.message.orEmpty().contains("rejected"))
        assertEquals(storedDeck, db.deckQueries.findById(EDITED_DECK.value).executeAsOne())
        assertEquals(listOf("travel"), storedTagNames())
        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
    }

    @Test
    fun `creating a deck with a tag another deck has does not duplicate it`() = runTest {
        insertDeck(OTHER_DECK, tags = listOf("travel"))

        decks.create(
            CreateDeckInput(id = EDITED_DECK, name = "Airport", description = "", tags = listOf(" Travel ")),
        )

        assertEquals(listOf("travel"), tagsOf(EDITED_DECK))
        assertEquals(listOf("travel"), tagsOf(OTHER_DECK))
        assertEquals(listOf("travel"), storedTagNames())
    }

    private suspend fun editTags(vararg tags: String) {
        decks.update(
            UpdateDeckInput(deckId = EDITED_DECK, name = "Edited", description = "Edited", tags = tags.toList()),
        )
    }

    private fun insertDeck(id: DeckId, tags: List<String>) {
        db.deckQueries.insert(
            id = id.value,
            name = "Stored",
            description = "Stored",
            createdAt = STORED_AT,
            updatedAt = STORED_AT,
            deletedAt = null,
        )
        tags.forEach { tag ->
            db.tagQueries.getOrCreateTags(name = tag, createdAt = STORED_AT)
            val tagId: String = db.tagQueries.findByName(tag).executeAsOne().id
            db.tagQueries.insertDeckTag(tagId = tagId, deckId = id.value, createdAt = STORED_AT)
        }
    }

    private fun rejectNewTagLinks() {
        val trigger: String = "CREATE TRIGGER reject_links BEFORE INSERT ON DeckTag " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private fun tagsOf(id: DeckId): List<String> = db.tagQueries
        .findByDeckId(id.value)
        .executeAsList()
        .map { it.name }
        .sorted()

    private fun storedTagNames(): List<String> = db.exportQueries
        .allTagsPaged(limit = ALL_ROWS, offset = 0)
        .executeAsList()
        .map { it.name }
        .sorted()

    private fun tagLinks(): List<DeckTag> = db.exportQueries
        .allDeckTagsPaged(limit = ALL_ROWS, offset = 0)
        .executeAsList()

    private companion object {
        val EDITED_DECK: DeckId = "edited-deck".toDeckId()
        val OTHER_DECK: DeckId = "other-deck".toDeckId()
        const val STORED_AT: Long = 1_000L
        const val DELETED_AT: Long = 2_000L
        const val ALL_ROWS: Long = 100L
    }
}
