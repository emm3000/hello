package com.emm.hello.newfeatures.deck

import androidx.lifecycle.viewModelScope
import com.emm.domain.deck.Deck
import com.emm.domain.deck.GetDecksUseCase
import com.emm.hello.core.mvi.MviViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class DecksViewModel(
    getDecksUseCase: GetDecksUseCase,
) : MviViewModel<DecksUiState, DecksUiIntent, DecksUiEffect>(
    initialState = DecksUiState(),
) {

    init {
        getDecksUseCase()
            .onEach { decks: List<Deck> -> setState { copy(decks = decks, isLoading = false) } }
            .launchIn(viewModelScope)
    }

    override fun onIntent(intent: DecksUiIntent) {
        when (intent) {
            is DecksUiIntent.DeckOpened -> sendEffect(DecksUiEffect.OpenDeckForm(intent.deckId))
            DecksUiIntent.CreateDeckRequested -> sendEffect(DecksUiEffect.OpenDeckForm(null))
            DecksUiIntent.StoreRequested -> sendEffect(DecksUiEffect.OpenStore)
        }
    }
}
