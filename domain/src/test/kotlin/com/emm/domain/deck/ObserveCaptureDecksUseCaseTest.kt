package com.emm.domain.deck

import app.cash.turbine.test
import com.emm.domain.ids.DeckId
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class ObserveCaptureDecksUseCaseTest {

    @Test
    fun `curated installs are not candidates when a user deck exists`() = runTest {
        val starter: Deck = deck(id = "starter", createdAt = OLDEST)
        val curated: Deck = deck(id = "curated-phrasal-verbs", createdAt = OLDEST.minusDays(1))

        val choice: CaptureDeckChoice = firstChoice(defaultDeckId = null, starter, curated)

        assertEquals(listOf(starter), choice.candidates)
        assertEquals(starter, choice.target)
    }

    @Test
    fun `every live deck is a candidate when only curated installs exist`() = runTest {
        val newer: Deck = deck(id = "curated-phrasal-verbs", createdAt = OLDEST.plusDays(1))
        val older: Deck = deck(id = "curated-spanish-traps", createdAt = OLDEST)

        val choice: CaptureDeckChoice = firstChoice(defaultDeckId = null, newer, older)

        assertEquals(listOf(newer, older), choice.candidates)
        assertEquals(older, choice.target)
    }

    @Test
    fun `a stored default outside the candidates falls back to the oldest candidate`() = runTest {
        val newer: Deck = deck(id = "travel", createdAt = OLDEST.plusDays(1))
        val older: Deck = deck(id = "starter", createdAt = OLDEST)
        val curated: Deck = deck(id = "curated-phrasal-verbs", createdAt = OLDEST.plusDays(2))

        val choice: CaptureDeckChoice = firstChoice(defaultDeckId = curated.id, newer, older, curated)

        assertEquals(older, choice.target)
    }

    @Test
    fun `after the default deck changes the next emission has the new target`() = runTest {
        val starter: Deck = deck(id = "starter", createdAt = OLDEST)
        val travel: Deck = deck(id = "travel", createdAt = OLDEST.plusDays(1))
        val liveDecks = MutableSharedFlow<List<Deck>>()
        val defaultDeckSelection = FakeDefaultDeckSelectionRepository(starter.id)
        val observeCaptureDecks = ObserveCaptureDecksUseCase(deckRepository(liveDecks), defaultDeckSelection)

        observeCaptureDecks().test {
            liveDecks.emit(listOf(starter, travel))
            assertEquals(starter, awaitItem().target)

            defaultDeckSelection.setDefaultDeckId(travel.id)
            liveDecks.emit(listOf(starter, travel))
            assertEquals(travel, awaitItem().target)
        }
    }

    private suspend fun firstChoice(defaultDeckId: DeckId?, vararg liveDecks: Deck): CaptureDeckChoice {
        val observeCaptureDecks = ObserveCaptureDecksUseCase(
            deckRepository = deckRepository(flowOf(liveDecks.toList())),
            defaultDeckSelectionRepository = FakeDefaultDeckSelectionRepository(defaultDeckId),
        )
        return observeCaptureDecks().first()
    }

    private fun deckRepository(liveDecks: Flow<List<Deck>>): DeckRepository {
        val repository = mockk<DeckRepository>()
        every { repository.deckWithFlashcardCount() } returns liveDecks
        return repository
    }

    private fun deck(id: String, createdAt: LocalDateTime): Deck = Deck(
        id = DeckId.from(id),
        name = id,
        description = "",
        createdAt = createdAt,
        cards = emptyList(),
        cardsCount = 0L,
    )

    private class FakeDefaultDeckSelectionRepository(
        private var defaultDeckId: DeckId?,
    ) : DefaultDeckSelectionRepository {

        override fun getDefaultDeckId(): DeckId? = defaultDeckId

        override fun setDefaultDeckId(deckId: DeckId?) {
            defaultDeckId = deckId
        }
    }

    private companion object {
        val OLDEST: LocalDateTime = LocalDateTime.of(2026, 1, 1, 0, 0)
    }
}
