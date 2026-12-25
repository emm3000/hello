package com.emm.hello.newfeatures.shared

import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.emm.domain.deck.RestoreDeckUseCase
import com.emm.domain.flashcard.RestoreFlashcardUseCase
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.hello.R
import com.emm.hello.core.mvi.MviViewModel
import com.emm.hello.logging.logError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class UndoOfferViewModel(
    undoEventHolder: UndoEventHolder,
    private val restoreFlashcard: RestoreFlashcardUseCase,
    private val restoreDeck: RestoreDeckUseCase,
) : MviViewModel<UndoOfferUiState, UndoOfferUiIntent, UndoOfferUiEffect>(
    initialState = UndoOfferUiState(),
) {

    init {
        undoEventHolder.events
            .onEach { offer: UndoEvent -> setState { copy(pendingOffers = pendingOffers + offer) } }
            .launchIn(viewModelScope)
    }

    override fun onIntent(intent: UndoOfferUiIntent) {
        when (intent) {
            is UndoOfferUiIntent.UndoClicked -> {
                withdraw(intent.offer)
                restore(intent.offer)
            }
            is UndoOfferUiIntent.OfferExpired -> withdraw(intent.offer)
        }
    }

    private fun withdraw(offer: UndoEvent) = setState { copy(pendingOffers = pendingOffers - offer) }

    // Whatever stops the restore, the user has to hear that the card or deck did not come back. Uncaught, tapping Undo would close the app.
    @Suppress("TooGenericExceptionCaught")
    private fun restore(offer: UndoEvent) = viewModelScope.launch {
        try {
            when (offer) {
                is UndoEvent.CardDeleted -> restoreFlashcard(offer.flashcardId.toFlashcardId(), offer.deletedAt)
                is UndoEvent.DeckDeleted -> restoreDeck(offer.deckId.toDeckId(), offer.deletedAt)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logError(TAG, "restore:error ${error.message}", error)
            sendEffect(UndoOfferUiEffect.ShowMessage(offer.restoreErrorRes()))
        }
    }
}

private const val TAG = "UndoOfferViewModel"

@StringRes
private fun UndoEvent.restoreErrorRes(): Int = when (this) {
    is UndoEvent.CardDeleted -> R.string.error_restore_card
    is UndoEvent.DeckDeleted -> R.string.error_restore_deck
}
