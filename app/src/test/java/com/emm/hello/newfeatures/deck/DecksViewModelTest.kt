package com.emm.hello.newfeatures.deck

import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.GetDecksUseCase
import com.emm.domain.deck.UpdateDeckInput
import com.emm.domain.ids.DeckId
import com.emm.hello.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import java.time.LocalDateTime
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class DecksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial state is loading with no decks`() = runTest {
        val repository = FakeDeckRepository(decks = emptyFlow())
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        assertThat(viewModel.state.value.isLoading).isTrue()
        assertThat(viewModel.state.value.decks).isEmpty()
        assertThat(viewModel.state.value.isEmpty).isFalse()
    }

    @Test
    fun `decks from the use case replace state and clear loading`() = runTest {
        val deckOne: Deck = buildDeck(id = "deck-1", name = "Viajes")
        val deckTwo: Deck = buildDeck(id = "deck-2", name = "Comida")
        val repository = FakeDeckRepository(decks = flowOf(listOf(deckOne, deckTwo)))
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        assertThat(viewModel.state.value.decks).containsExactly(deckOne, deckTwo).inOrder()
        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.isEmpty).isFalse()
    }

    @Test
    fun `empty deck list clears loading and marks state empty`() = runTest {
        val repository = FakeDeckRepository(decks = flowOf(emptyList()))
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.isEmpty).isTrue()
    }

    @Test
    fun `deck opened emits open deck form with its id`() = runTest {
        val repository = FakeDeckRepository()
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        val effectDeferred: Deferred<List<DecksUiEffect>> =
            backgroundScope.async { viewModel.effect.take(1).toList() }
        viewModel.onIntent(DecksUiIntent.DeckOpened("deck-1"))

        val effects: List<DecksUiEffect> = effectDeferred.await()
        assertThat(effects).containsExactly(DecksUiEffect.OpenDeckForm("deck-1"))
    }

    @Test
    fun `create deck requested emits open deck form without id`() = runTest {
        val repository = FakeDeckRepository()
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        val effectDeferred: Deferred<List<DecksUiEffect>> =
            backgroundScope.async { viewModel.effect.take(1).toList() }
        viewModel.onIntent(DecksUiIntent.CreateDeckRequested)

        val effects: List<DecksUiEffect> = effectDeferred.await()
        assertThat(effects).containsExactly(DecksUiEffect.OpenDeckForm(null))
    }

    @Test
    fun `store requested emits open store`() = runTest {
        val repository = FakeDeckRepository()
        val viewModel = DecksViewModel(getDecksUseCase = GetDecksUseCase(repository))

        val effectDeferred: Deferred<List<DecksUiEffect>> =
            backgroundScope.async { viewModel.effect.take(1).toList() }
        viewModel.onIntent(DecksUiIntent.StoreRequested)

        val effects: List<DecksUiEffect> = effectDeferred.await()
        assertThat(effects).containsExactly(DecksUiEffect.OpenStore)
    }

    private fun buildDeck(id: String, name: String): Deck = Deck(
        id = DeckId.from(id),
        name = name,
        description = "",
        createdAt = LocalDateTime.parse("2026-01-01T00:00:00"),
        cards = emptyList(),
        cardsCount = 0L,
    )

    private class FakeDeckRepository(
        private val decks: Flow<List<Deck>> = emptyFlow(),
    ) : DeckRepository {

        override suspend fun create(deck: CreateDeckInput) = Unit

        override suspend fun update(input: UpdateDeckInput) = Unit

        override suspend fun softDeleteDeck(deckId: DeckId): Long = 0L

        override suspend fun restoreDeck(deckId: DeckId, deletedAt: Long) = Unit

        override fun fetchById(deckId: DeckId): Flow<Deck?> = emptyFlow()

        override fun fetchAll(): Flow<List<Deck>> = emptyFlow()

        override fun deckWithFlashcardCount(): Flow<List<Deck>> = decks
    }
}
