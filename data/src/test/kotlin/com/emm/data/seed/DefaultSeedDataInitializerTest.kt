package com.emm.data.seed

import android.content.SharedPreferences
import com.emm.data.CardInsertObservingDriver
import com.emm.data.HelloDb
import com.emm.data.deck.DefaultDeckRepository
import com.emm.data.deck.DefaultDeckSelectionPreferencesRepository
import com.emm.data.deck.DefaultTagRepository
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.data.library.DefaultLibraryRepository
import com.emm.data.remote.DataStore
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toDeckId
import com.emm.domain.library.LibraryFlashcard
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultSeedDataInitializerTest {

    private lateinit var driver: CardInsertObservingDriver
    private lateinit var decks: DefaultDeckRepository
    private lateinit var flashcards: DefaultFlashcardRepository
    private lateinit var library: DefaultLibraryRepository
    private lateinit var dataStore: DataStore
    private lateinit var deckSelection: DefaultDeckSelectionPreferencesRepository
    private lateinit var seedDataInitializer: DefaultSeedDataInitializer

    @Before
    fun setUp() {
        driver = CardInsertObservingDriver.inMemory()
        val db = HelloDb(driver)
        decks = DefaultDeckRepository(db, DefaultTagRepository(db))
        flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
        library = DefaultLibraryRepository(db = db, ioDispatcher = Dispatchers.IO)
        dataStore = DataStore(inMemoryPreferences())
        deckSelection = DefaultDeckSelectionPreferencesRepository(dataStore)
        seedDataInitializer = DefaultSeedDataInitializer(
            db = db,
            json = Json,
            ioDispatcher = Dispatchers.IO,
            deckRepository = decks,
            dataStore = dataStore,
            deckSelectionRepository = deckSelection,
            deckName = DECK_NAME,
        )
    }

    @Test
    fun `a new install gets the starter deck as its default deck`() = runTest {
        seedDataInitializer.ensureSeeded()

        assertStarterDeckIsWhole()
    }

    @Test
    fun `a starter card keeps its texts and its example, and is ready to study`() = runTest {
        seedDataInitializer.ensureSeeded()

        val card: Flashcard = flashcards.fetchById(storedCards().first { it.word == "water" }.id).flashcard
        assertEquals("agua", card.translation)
        assertEquals("The clear liquid that fills rivers and falls as rain.", card.meaning)
        assertEquals("/ˈwɔːtər/", card.phonetic)
        assertEquals("noun", card.partOfSpeech)
        assertEquals(EnrichmentStatus.ENRICHED, card.enrichmentStatus)
        assertEquals(listOf("I drink a glass of water every morning."), card.examples.map { it.text })
        assertEquals(listOf("Bebo un vaso de agua cada mañana."), card.examples.map { it.translation })
        assertEquals(listOf("main"), card.examples.map { it.type })
    }

    @Test
    fun `a card that cannot be saved leaves nothing`() = runTest {
        driver.rejectInsert(table = "Flashcard", condition = "NEW.word = 'friend'")

        val seeding: Result<Unit> = runCatching { seedDataInitializer.ensureSeeded() }

        assertTrue(seeding.isFailure)
        assertNothingSeeded()
    }

    @Test
    fun `an example that cannot be saved leaves nothing`() = runTest {
        driver.rejectInsert(table = "FlashcardExample", condition = "NEW.text = 'My best friend lives next door.'")

        val seeding: Result<Unit> = runCatching { seedDataInitializer.ensureSeeded() }

        assertTrue(seeding.isFailure)
        assertNothingSeeded()
    }

    @Test
    fun `a start cancelled in the middle leaves nothing`() = runTest {
        cancelSeedingAfterCard(position = 2)

        assertNothingSeeded()
    }

    @Test
    fun `the start after a failed one seeds the whole deck`() = runTest {
        driver.rejectInsert(table = "Flashcard", condition = "NEW.word = 'friend'")
        runCatching { seedDataInitializer.ensureSeeded() }
        driver.acceptEveryInsert()

        seedDataInitializer.ensureSeeded()

        assertStarterDeckIsWhole()
    }

    @Test
    fun `the start after a cancelled one seeds the whole deck`() = runTest {
        cancelSeedingAfterCard(position = 2)

        seedDataInitializer.ensureSeeded()

        assertStarterDeckIsWhole()
    }

    @Test
    fun `the start after a stop between the saved deck and the flag chooses that deck and adds no copy`() = runTest {
        cancelSeedingAfterCard(position = STARTER_WORDS.size)
        assertEquals(1, storedDecks().size)
        assertNull(deckSelection.getDefaultDeckId())
        assertFalse(dataStore.hasSeededStarterDeck)

        seedDataInitializer.ensureSeeded()

        assertStarterDeckIsWhole()
    }

    @Test
    fun `a user with decks and no flag is not seeded`() = runTest {
        decks.create(CreateDeckInput(name = "Travel", description = ""))
        decks.create(CreateDeckInput(name = "Work", description = ""))

        seedDataInitializer.ensureSeeded()

        assertEquals(setOf("Travel", "Work"), storedDecks().map { it.name }.toSet())
        assertEquals(emptyList<String>(), storedCards().map { it.word })
        assertNull(deckSelection.getDefaultDeckId())
        assertTrue(dataStore.hasSeededStarterDeck)
    }

    @Test
    fun `a user's only deck becomes the default when there is no flag, and nothing is seeded`() = runTest {
        val travelId: DeckId = "travel".toDeckId()
        decks.create(CreateDeckInput(name = "Travel", description = "For the trip", id = travelId))
        flashcards.create(
            CreateFlashcardInput(
                deckId = travelId,
                word = "ticket",
                meaning = "",
                translation = "boleto",
                phonetic = "",
            ),
        )
        val decksBefore: List<Deck> = storedDecks()
        val cardsBefore: List<LibraryFlashcard> = storedCards()

        seedDataInitializer.ensureSeeded()

        assertEquals(travelId, deckSelection.getDefaultDeckId())
        assertEquals(decksBefore, storedDecks())
        assertEquals(cardsBefore, storedCards())
        assertTrue(dataStore.hasSeededStarterDeck)
    }

    @Test
    fun `a starter deck the user deleted does not come back`() = runTest {
        seedDataInitializer.ensureSeeded()
        decks.softDeleteDeck(storedDecks().single().id)

        seedDataInitializer.ensureSeeded()

        assertEquals(emptyList<Deck>(), storedDecks())
    }

    private suspend fun TestScope.cancelSeedingAfterCard(position: Int) {
        val seeding: Job = launch(start = CoroutineStart.LAZY) { seedDataInitializer.ensureSeeded() }
        driver.onCardInserted = { cardCount -> if (cardCount == position) seeding.cancel() }

        seeding.join()

        assertTrue(seeding.isCancelled)
        driver.onCardInserted = {}
    }

    private suspend fun assertNothingSeeded() {
        assertEquals(emptyList<String>(), storedCards().map { it.word })
        assertEquals(emptyList<String>(), storedDecks().map { it.name })
        assertNull(deckSelection.getDefaultDeckId())
        assertFalse(dataStore.hasSeededStarterDeck)
    }

    private suspend fun assertStarterDeckIsWhole() {
        val starterDeck: Deck = storedDecks().single()
        assertEquals(DECK_NAME, starterDeck.name)
        assertEquals(STARTER_WORDS.reversed(), storedCards().map { it.word })
        storedCards().forEach { card ->
            assertEquals(starterDeck.id, card.deckId)
            assertEquals(1, flashcards.fetchById(card.id).flashcard.examples.size)
        }
        assertEquals(starterDeck.id, deckSelection.getDefaultDeckId())
        assertTrue(dataStore.hasSeededStarterDeck)
    }

    private suspend fun storedDecks(): List<Deck> = decks.fetchAll().first()

    private suspend fun storedCards(): List<LibraryFlashcard> = library.observeLibrary().first()

    private fun inMemoryPreferences(): SharedPreferences {
        val stored: MutableMap<String, Any> = mutableMapOf()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putBoolean(any(), any()) } answers {
            stored[firstArg()] = secondArg<Boolean>()
            editor
        }
        every { editor.putString(any(), any()) } answers {
            stored[firstArg()] = secondArg<String>()
            editor
        }
        val preferences = mockk<SharedPreferences>()
        every { preferences.edit() } returns editor
        every { preferences.getBoolean(any(), any()) } answers { stored[firstArg()] as Boolean? ?: secondArg() }
        every { preferences.getString(any(), any()) } answers { stored[firstArg()] as String? ?: secondArg() }
        return preferences
    }

    private companion object {
        const val DECK_NAME: String = "First words"
        val STARTER_WORDS: List<String> =
            listOf("hello", "water", "friend", "to eat", "house", "book", "to work", "thank you")
    }
}
