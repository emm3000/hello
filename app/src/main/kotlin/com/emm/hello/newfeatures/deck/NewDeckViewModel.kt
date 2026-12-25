package com.emm.hello.newfeatures.deck

import androidx.lifecycle.viewModelScope
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.SoftDeleteDeckUseCase
import com.emm.domain.deck.Tag
import com.emm.domain.deck.UpdateDeckInput
import com.emm.domain.deck.UpdateDeckUseCase
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toDeckId
import com.emm.hello.R
import com.emm.hello.core.mvi.MviViewModel
import com.emm.hello.logging.logError
import com.emm.hello.newfeatures.shared.UndoEvent
import com.emm.hello.newfeatures.shared.UndoEventHolder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

class NewDeckViewModel(
    private val deckRepository: DeckRepository,
    private val updateDeckUseCase: UpdateDeckUseCase,
    private val softDeleteDeckUseCase: SoftDeleteDeckUseCase,
    private val undoEventHolder: UndoEventHolder,
    formMode: DeckFormMode,
) : MviViewModel<NewDeckUiState, NewDeckUiIntent, NewDeckUiEffect>(
    initialState = NewDeckUiState(formMode = formMode),
) {

    init {
        val mode: DeckFormMode = currentState.formMode
        if (mode is DeckFormMode.Edit) {
            loadDeck()
            observeOtherDecks(mode.deckId.toDeckId())
        }
    }

    override fun onIntent(intent: NewDeckUiIntent) {
        when (intent) {
            is NewDeckUiIntent.NameChanged -> setState { copy(name = intent.name) }
            is NewDeckUiIntent.DescriptionChanged -> setState { copy(description = intent.description) }
            is NewDeckUiIntent.TagsChanged -> setState { copy(tags = intent.tags.normalizeTags()) }
            NewDeckUiIntent.Submit -> handleSubmit()
            NewDeckUiIntent.DeleteDeck -> setState { copy(isDeleteConfirmationVisible = true) }
            NewDeckUiIntent.ConfirmDeleteDeck -> deleteDeck()
            NewDeckUiIntent.DismissDeleteDeck -> setState { copy(isDeleteConfirmationVisible = false) }
        }
    }

    private fun observeOtherDecks(editedDeckId: DeckId) {
        deckRepository.fetchAll()
            .onEach { liveDecks: List<Deck> ->
                val hasOtherDecks: Boolean = liveDecks.any { it.id != editedDeckId }
                setState { copy(hasOtherDecks = hasOtherDecks) }
            }
            .launchIn(viewModelScope)
    }

    // If the deck cannot be read, the user hears it and the form stops loading. Uncaught, opening a deck to edit it would close the app.
    @Suppress("TooGenericExceptionCaught")
    private fun loadDeck() = viewModelScope.launch {
        val deckId = (currentState.formMode as DeckFormMode.Edit).deckId
        setState { copy(isLoading = true) }
        try {
            val deck = deckRepository.fetchById(deckId.toDeckId()).first()
            if (deck == null) {
                setState { copy(isLoading = false) }
                sendEffect(NewDeckUiEffect.ShowMessage(R.string.error_load_deck))
                return@launch
            }
            setState {
                copy(
                    name = deck.name,
                    description = deck.description,
                    tags = deck.tags.map(Tag::value),
                    isLoading = false,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "loadDeck:error ${e.message}", e)
            setState { copy(isLoading = false) }
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.error_load_deck))
        }
    }

    private fun handleSubmit() = viewModelScope.launch {
        val current = currentState
        if (!current.isValid || current.isLoading) return@launch

        setState { copy(isLoading = true) }
        when (current.formMode) {
            DeckFormMode.Create -> createDeck(current)
            is DeckFormMode.Edit -> updateDeck(current)
        }
    }

    // The name and tags stay in the form and the user can press Create again. Uncaught, the error would close the app and lose them.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun createDeck(state: NewDeckUiState) {
        try {
            deckRepository.create(
                CreateDeckInput(
                    name = state.name,
                    description = state.description,
                    tags = state.tags,
                )
            )
            setState { NewDeckUiState() }
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.deck_created_message))
            sendEffect(NewDeckUiEffect.NavigateBack)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "createDeck:error ${e.message}", e)
            setState { copy(isLoading = false) }
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.error_create_deck))
        }
    }

    // The user hears that the deck was not deleted. Uncaught, confirming the delete would close the app.
    @Suppress("TooGenericExceptionCaught")
    private fun deleteDeck() = viewModelScope.launch {
        val mode: DeckFormMode = currentState.formMode
        if (mode !is DeckFormMode.Edit) return@launch

        setState { copy(isDeleteConfirmationVisible = false) }
        try {
            val deletedAt: Long = softDeleteDeckUseCase(mode.deckId.toDeckId())
            undoEventHolder.tryEmit(
                UndoEvent.DeckDeleted(
                    deckId = mode.deckId,
                    deletedAt = deletedAt,
                    deckName = currentState.name,
                )
            )
            sendEffect(NewDeckUiEffect.DeckDeleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "deleteDeck:error ${e.message}", e)
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.error_delete_deck))
        }
    }

    // The changes stay in the form with a message that they were not saved. Uncaught, the error would close the app and lose them.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun updateDeck(state: NewDeckUiState) {
        val deckId = (state.formMode as DeckFormMode.Edit).deckId
        try {
            updateDeckUseCase(
                UpdateDeckInput(
                    deckId = deckId.toDeckId(),
                    name = state.name,
                    description = state.description,
                    tags = state.tags,
                )
            )
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.deck_updated_message))
            sendEffect(NewDeckUiEffect.NavigateBack)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "updateDeck:error ${e.message}", e)
            setState { copy(isLoading = false) }
            sendEffect(NewDeckUiEffect.ShowMessage(R.string.error_update_deck))
        }
    }
}

private const val TAG = "NewDeckViewModel"

private fun List<String>.normalizeTags(): List<String> =
    map { it.lowercase().trim() }
        .filter { it.isNotBlank() }
        .distinct()
