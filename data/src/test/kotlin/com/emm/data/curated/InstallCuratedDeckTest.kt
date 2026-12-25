package com.emm.data.curated

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.deck.DefaultDeckRepository
import com.emm.data.deck.DefaultTagRepository
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.data.library.DefaultLibraryRepository
import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.curated.CuratedDeck
import com.emm.domain.curated.GetCuratedDecksUseCase
import com.emm.domain.curated.InstallCuratedDeckUseCase
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardDetail
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.library.LibraryFlashcard
import java.util.Properties
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class InstallCuratedDeckTest {

    private lateinit var driver: CardInsertObservingDriver
    private lateinit var decks: DefaultDeckRepository
    private lateinit var flashcards: DefaultFlashcardRepository
    private lateinit var library: DefaultLibraryRepository
    private lateinit var installCuratedDeck: InstallCuratedDeckUseCase

    @Before
    fun setUp() {
        val foreignKeysOn: Properties = Properties().apply { put("foreign_keys", "true") }
        driver = CardInsertObservingDriver(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn))
        HelloDb.Schema.create(driver)
        val db = HelloDb(driver)
        decks = DefaultDeckRepository(db, DefaultTagRepository(db))
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
        library = DefaultLibraryRepository(db = db, ioDispatcher = Dispatchers.IO)
        installCuratedDeck = InstallCuratedDeckUseCase(
            catalog = BundledCuratedDeckCatalog(),
            curatedDeckRepository = DefaultCuratedDeckRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO),
            validateGeneratedLearningNoteUseCase = ValidateGeneratedLearningNoteUseCase(),
            generatedLearningNoteMapper = GeneratedLearningNoteMapper(),
        )
    }

    @Test
    fun `a card that cannot be saved leaves nothing and Install is offered again`() = runTest {
        rejectInsert(table = "Flashcard", condition = "NEW.word = 'still'")

        val installation: Result<Unit> = runCatching { installCuratedDeck(CURATED_DECK.id) }

        assertTrue(installation.isFailure)
        assertNothingInstalled()
    }

    @Test
    fun `an example that cannot be saved leaves nothing and Install is offered again`() = runTest {
        rejectInsert(table = "FlashcardExample", condition = "NEW.text = 'I''m still working on it.'")

        val installation: Result<Unit> = runCatching { installCuratedDeck(CURATED_DECK.id) }

        assertTrue(installation.isFailure)
        assertNothingInstalled()
    }

    @Test
    fun `a tag that cannot be saved leaves nothing and Install is offered again`() = runTest {
        rejectInsert(table = "Tag", condition = "NEW.name = 'llamadas'")

        val installation: Result<Unit> = runCatching { installCuratedDeck(CURATED_DECK.id) }

        assertTrue(installation.isFailure)
        assertNothingInstalled()
    }

    @Test
    fun `leaving in the middle of an install leaves nothing and Install is offered again`() = runTest {
        val installation: Job = launch(start = CoroutineStart.LAZY) { installCuratedDeck(CURATED_DECK.id) }
        driver.onCardInserted = { cardCount -> if (cardCount == 2) installation.cancel() }

        installation.join()

        assertTrue(installation.isCancelled)
        assertNothingInstalled()
    }

    @Test
    fun `an install that failed can be tried again and is whole`() = runTest {
        rejectInsert(table = "Flashcard", condition = "NEW.word = 'still'")
        runCatching { installCuratedDeck(CURATED_DECK.id) }
        driver.execute(identifier = null, sql = "DROP TRIGGER reject_insert", parameters = 0)

        installCuratedDeck(CURATED_DECK.id)

        assertTrue(isInstalled())
        assertEquals(CURATED_DECK.notes.size, installedCards().size)
    }

    @Test
    fun `an installed deck keeps the catalog's id, texts and tags`() = runTest {
        installCuratedDeck(CURATED_DECK.id)

        val deck: Deck? = decks.fetchById(CURATED_DECK.installedDeckId).first()
        assertEquals("curated-first-calls", deck?.id?.value)
        assertEquals("Primeras llamadas", deck?.name)
        assertEquals(CURATED_DECK.description, deck?.description)
        assertEquals(setOf("trabajo", "básico", "llamadas"), deck?.tags?.map { it.value }?.toSet())
    }

    @Test
    fun `an installed card keeps the note, its example and its study cards, and is ready to study`() = runTest {
        installCuratedDeck(CURATED_DECK.id)

        val detail: FlashcardDetail = flashcards.fetchById(installedCards().first { it.word == "already" }.id)
        val card: Flashcard = detail.flashcard
        assertEquals("ya", card.translation)
        assertEquals("before now, sooner than someone expected.", card.meaning)
        assertEquals("ɔːlˈredi", card.phonetic)
        assertEquals(EnrichmentStatus.ENRICHED, card.enrichmentStatus)
        assertEquals(listOf("I already pushed the fix."), card.examples.map { it.text })
        assertEquals(listOf("Ya subí el arreglo."), card.examples.map { it.translation })
        assertEquals(listOf("main"), card.examples.map { it.type })
        assertEquals(CURATED_DECK.notes.first().cards, detail.studyCards)
        assertEquals(CURATED_DECK.notes.first().qualityChecks, detail.qualityChecks)
    }

    @Test
    fun `the library lists an installed deck in catalog order, last note first`() = runTest {
        installCuratedDeck(CURATED_DECK.id)

        val catalogWords: List<String> = CURATED_DECK.notes.map { it.expression.value }
        assertEquals(catalogWords.reversed(), installedCards().map { it.word })
    }

    @Test
    fun `installing a complete deck again adds nothing`() = runTest {
        installCuratedDeck(CURATED_DECK.id)
        val cardsBefore: List<LibraryFlashcard> = installedCards()

        installCuratedDeck(CURATED_DECK.id)

        assertEquals(cardsBefore, installedCards())
    }

    @Test
    fun `a card the user deleted does not come back when its deck is installed again`() = runTest {
        installCuratedDeck(CURATED_DECK.id)
        flashcards.softDeleteFlashcard(installedCards().first { it.word == "already" }.id)

        installCuratedDeck(CURATED_DECK.id)

        assertEquals(CURATED_DECK.notes.size - 1, installedCards().size)
    }

    @Test
    fun `a deck left halfway by an older version stays as it is`() = runTest {
        decks.create(CreateDeckInput(name = CURATED_DECK.name, description = "", id = CURATED_DECK.installedDeckId))

        installCuratedDeck(CURATED_DECK.id)

        assertEquals(emptyList<String>(), installedCards().map { it.word })
    }

    @Test
    fun `a deleted deck can be installed again and is whole`() = runTest {
        installCuratedDeck(CURATED_DECK.id)
        decks.softDeleteDeck(CURATED_DECK.installedDeckId)
        assertFalse(isInstalled())

        installCuratedDeck(CURATED_DECK.id)

        assertTrue(isInstalled())
        assertEquals(CURATED_DECK.notes.size, installedCards().size)
    }

    private suspend fun assertNothingInstalled() {
        assertEquals(emptyList<String>(), installedCards().map { it.word })
        assertFalse(isInstalled())
    }

    private suspend fun isInstalled(): Boolean =
        GetCuratedDecksUseCase(BundledCuratedDeckCatalog(), decks)().first()
            .first { listing -> listing.deck.id == CURATED_DECK.id }
            .isInstalled

    private suspend fun installedCards(): List<LibraryFlashcard> =
        library.observeLibrary().first().filter { card -> card.deckId == CURATED_DECK.installedDeckId }

    private fun rejectInsert(table: String, condition: String) {
        val trigger = "CREATE TRIGGER reject_insert BEFORE INSERT ON $table WHEN $condition " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    private class CardInsertObservingDriver(private val driver: SqlDriver) : SqlDriver by driver {

        var onCardInserted: (cardCount: Int) -> Unit = {}
        private var cardCount: Int = 0

        override fun execute(
            identifier: Int?,
            sql: String,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<Long> {
            val result: QueryResult<Long> = driver.execute(identifier, sql, parameters, binders)
            if ("INTO Flashcard (" in sql) {
                cardCount += 1
                onCardInserted(cardCount)
            }
            return result
        }
    }

    private companion object {
        val CURATED_DECK: CuratedDeck = BundledCuratedDeckCatalog().decks().first()
    }
}
