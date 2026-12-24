package com.emm.hello.newfeatures.shared

import app.cash.turbine.test
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.RestoreDeckUseCase
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.RestoreFlashcardUseCase
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.hello.MainDispatcherRule
import com.emm.hello.R
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class UndoOfferViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val undoEventHolder = UndoEventHolder()
    private val flashcardRepository = FakeFlashcardRepository()
    private val deckRepository = FakeDeckRepository()

    @Test
    fun `a deleted card gives exactly one offer`() = runTest {
        val viewModel = buildViewModel()

        undoEventHolder.tryEmit(CARD_DELETED)

        assertThat(viewModel.state.value.pendingOffers).containsExactly(CARD_DELETED)
        assertThat(viewModel.state.value.currentOffer).isEqualTo(CARD_DELETED)
    }

    @Test
    fun `a deleted deck gives exactly one offer`() = runTest {
        val viewModel = buildViewModel()

        undoEventHolder.tryEmit(DECK_DELETED)

        assertThat(viewModel.state.value.pendingOffers).containsExactly(DECK_DELETED)
        assertThat(viewModel.state.value.currentOffer).isEqualTo(DECK_DELETED)
    }

    @Test
    fun `two quick deletes are offered one after the other, in order`() = runTest {
        val viewModel = buildViewModel()

        undoEventHolder.tryEmit(CARD_DELETED)
        undoEventHolder.tryEmit(DECK_DELETED)

        assertThat(viewModel.state.value.pendingOffers).containsExactly(CARD_DELETED, DECK_DELETED).inOrder()
        assertThat(viewModel.state.value.currentOffer).isEqualTo(CARD_DELETED)

        viewModel.onIntent(UndoOfferUiIntent.OfferExpired(CARD_DELETED))

        assertThat(viewModel.state.value.currentOffer).isEqualTo(DECK_DELETED)
    }

    @Test
    fun `an expired offer is gone and restores nothing`() = runTest {
        val viewModel = buildViewModel()
        undoEventHolder.tryEmit(CARD_DELETED)

        viewModel.onIntent(UndoOfferUiIntent.OfferExpired(CARD_DELETED))

        assertThat(viewModel.state.value.currentOffer).isNull()
        assertThat(flashcardRepository.restored).isEmpty()
    }

    @Test
    fun `undo restores the card with the time it was deleted`() = runTest {
        val viewModel = buildViewModel()
        undoEventHolder.tryEmit(CARD_DELETED)

        viewModel.effect.test {
            viewModel.onIntent(UndoOfferUiIntent.UndoClicked(CARD_DELETED))
            expectNoEvents()
        }

        assertThat(flashcardRepository.restored).containsExactly(CARD_ID to DELETED_AT)
        assertThat(viewModel.state.value.currentOffer).isNull()
    }

    @Test
    fun `undo restores the deck with the time it was deleted`() = runTest {
        val viewModel = buildViewModel()
        undoEventHolder.tryEmit(DECK_DELETED)

        viewModel.effect.test {
            viewModel.onIntent(UndoOfferUiIntent.UndoClicked(DECK_DELETED))
            expectNoEvents()
        }

        assertThat(deckRepository.restored).containsExactly(DECK_ID to DELETED_AT)
        assertThat(viewModel.state.value.currentOffer).isNull()
    }

    @Test
    fun `a failed card restore reports the error`() = runTest {
        flashcardRepository.shouldFailRestore = true
        val viewModel = buildViewModel()
        undoEventHolder.tryEmit(CARD_DELETED)

        viewModel.effect.test {
            viewModel.onIntent(UndoOfferUiIntent.UndoClicked(CARD_DELETED))

            assertThat(awaitItem()).isEqualTo(UndoOfferUiEffect.ShowMessage(R.string.error_restore_card))
        }
    }

    @Test
    fun `a failed deck restore reports the error`() = runTest {
        deckRepository.shouldFailRestore = true
        val viewModel = buildViewModel()
        undoEventHolder.tryEmit(DECK_DELETED)

        viewModel.effect.test {
            viewModel.onIntent(UndoOfferUiIntent.UndoClicked(DECK_DELETED))

            assertThat(awaitItem()).isEqualTo(UndoOfferUiEffect.ShowMessage(R.string.error_restore_deck))
        }
    }

    private fun buildViewModel(): UndoOfferViewModel = UndoOfferViewModel(
        undoEventHolder = undoEventHolder,
        restoreFlashcard = RestoreFlashcardUseCase(flashcardRepository),
        restoreDeck = RestoreDeckUseCase(deckRepository),
    )

    private class FakeFlashcardRepository : FlashcardRepository by mockk() {
        val restored: MutableList<Pair<FlashcardId, Long>> = mutableListOf()
        var shouldFailRestore: Boolean = false

        override suspend fun restoreFlashcard(flashcardId: FlashcardId, deletedAt: Long) {
            if (shouldFailRestore) error("restore failed")
            restored += flashcardId to deletedAt
        }
    }

    private class FakeDeckRepository : DeckRepository by mockk() {
        val restored: MutableList<Pair<DeckId, Long>> = mutableListOf()
        var shouldFailRestore: Boolean = false

        override suspend fun restoreDeck(deckId: DeckId, deletedAt: Long) {
            if (shouldFailRestore) error("restore failed")
            restored += deckId to deletedAt
        }
    }

    private companion object {
        const val DELETED_AT: Long = 1_700_000_000_000L
        val CARD_ID: FlashcardId = "card-1".toFlashcardId()
        val DECK_ID: DeckId = "deck-1".toDeckId()
        val CARD_DELETED = UndoEvent.CardDeleted(flashcardId = "card-1", deletedAt = DELETED_AT)
        val DECK_DELETED = UndoEvent.DeckDeleted(deckId = "deck-1", deletedAt = DELETED_AT, deckName = "Viajes")
    }
}
