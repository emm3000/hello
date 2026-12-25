package com.emm.hello.newfeatures.card

import androidx.lifecycle.viewModelScope
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.flashcard.UpdateFlashcardUseCase
import com.emm.domain.ids.toFlashcardId
import com.emm.hello.R
import com.emm.hello.core.mvi.MviViewModel
import com.emm.hello.logging.logError
import com.emm.hello.newfeatures.shared.UndoEvent
import com.emm.hello.newfeatures.shared.UndoEventHolder
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

class EditFlashcardViewModel(
    private val flashcardId: String,
    private val flashcardRepository: FlashcardRepository,
    private val updateFlashcardUseCase: UpdateFlashcardUseCase,
    private val undoEventHolder: UndoEventHolder,
) : MviViewModel<EditFlashcardUiState, EditFlashcardUiIntent, EditFlashcardUiEffect>(
    initialState = EditFlashcardUiState(flashcardId = flashcardId),
) {

    private var openedForm: EditFlashcardUiState = currentState

    init {
        loadFlashcard()
    }

    override fun onIntent(intent: EditFlashcardUiIntent) {
        when (intent) {
            is EditFlashcardUiIntent.WordChanged -> handleWordChanged(intent.word)
            is EditFlashcardUiIntent.MeaningChanged -> setState { copy(meaning = intent.meaning) }
            is EditFlashcardUiIntent.TranslationChanged -> setState { copy(translation = intent.translation) }
            is EditFlashcardUiIntent.ExampleTextChanged -> setState { copy(exampleText = intent.text) }
            is EditFlashcardUiIntent.ExampleTranslationChanged -> {
                setState { copy(exampleTranslation = intent.translation) }
            }
            is EditFlashcardUiIntent.PartOfSpeechChanged -> setState { copy(partOfSpeech = intent.partOfSpeech) }
            is EditFlashcardUiIntent.PhoneticChanged -> setState { copy(phonetic = intent.phonetic) }
            EditFlashcardUiIntent.CloseClicked -> sendEffect(EditFlashcardUiEffect.NavigateBack)
            EditFlashcardUiIntent.Submit -> handleSubmit()
            EditFlashcardUiIntent.DeleteFlashcard -> setState { copy(isDeleteConfirmationVisible = true) }
            EditFlashcardUiIntent.ConfirmDeleteFlashcard -> handleDelete()
            EditFlashcardUiIntent.DismissDeleteFlashcard -> setState { copy(isDeleteConfirmationVisible = false) }
        }
    }

    // If the card cannot be read, the user gets a message instead of an endless spinner or a closed app.
    @Suppress("TooGenericExceptionCaught")
    private fun loadFlashcard() = viewModelScope.launch {
        setState { copy(isLoading = true) }
        try {
            val card: Flashcard = flashcardRepository.fetchById(flashcardId.toFlashcardId()).flashcard
            val firstExample: Example? = card.examples.firstOrNull()
            setState {
                copy(
                    word = card.word,
                    meaning = card.meaning,
                    translation = card.translation,
                    exampleText = firstExample?.text.orEmpty(),
                    exampleTranslation = firstExample?.translation.orEmpty(),
                    partOfSpeech = card.partOfSpeech,
                    phonetic = card.phonetic,
                    isLoading = false,
                )
            }
            openedForm = currentState
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "loadFlashcard:error ${e.message}", e)
            setState { copy(isLoading = false) }
            sendEffect(EditFlashcardUiEffect.ShowMessage(R.string.error_load_card))
        }
    }

    private fun handleWordChanged(word: String) {
        val error: Int? = if (word.isBlank()) R.string.validation_word_required else null
        setState { copy(word = word, wordError = error) }
    }

    // The user keeps the text they typed and can press Save again. Uncaught, the error would close the app and lose the edit.
    @Suppress("TooGenericExceptionCaught")
    private fun handleSubmit() = viewModelScope.launch {
        val current: EditFlashcardUiState = currentState
        if (!current.isValid || current.isSubmitting) return@launch

        setState { copy(isSubmitting = true) }
        try {
            updateFlashcardUseCase(changesSinceOpened(typed = current))
            sendEffect(EditFlashcardUiEffect.ShowMessage(R.string.card_updated_message))
            sendEffect(EditFlashcardUiEffect.NavigateBack)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "handleSubmit:error ${e.message}", e)
            setState { copy(isSubmitting = false) }
            sendEffect(EditFlashcardUiEffect.ShowMessage(R.string.error_save_card))
        }
    }

    private fun changesSinceOpened(typed: EditFlashcardUiState): UpdateFlashcardInput = UpdateFlashcardInput(
        flashcardId = flashcardId.toFlashcardId(),
        word = typed.word.ifChangedFrom(openedForm.word),
        meaning = typed.meaning.ifChangedFrom(openedForm.meaning),
        translation = typed.translation.ifChangedFrom(openedForm.translation),
        phonetic = typed.phonetic.ifChangedFrom(openedForm.phonetic),
        partOfSpeech = typed.partOfSpeech.ifChangedFrom(openedForm.partOfSpeech),
        exampleText = typed.exampleText.ifChangedFrom(openedForm.exampleText),
        exampleTranslation = exampleTranslationToSave(typed),
    )

    private fun exampleTranslationToSave(typed: EditFlashcardUiState): String? {
        val hasChangedSentence: Boolean = typed.exampleText != openedForm.exampleText
        if (hasChangedSentence) return typed.exampleTranslation

        return typed.exampleTranslation.ifChangedFrom(openedForm.exampleTranslation)
    }

    private fun String.ifChangedFrom(opened: String): String? = takeIf { it != opened }

    // The form stays open and says the card was not deleted. Uncaught, the error would close the app on top of unsaved edits.
    @Suppress("TooGenericExceptionCaught")
    private fun handleDelete() = viewModelScope.launch {
        setState { copy(isDeleteConfirmationVisible = false) }
        try {
            val deletedAt: Long = flashcardRepository.softDeleteFlashcard(flashcardId.toFlashcardId())
            undoEventHolder.tryEmit(
                UndoEvent.CardDeleted(flashcardId = flashcardId, deletedAt = deletedAt)
            )
            sendEffect(EditFlashcardUiEffect.FlashcardDeleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "handleDelete:error ${e.message}", e)
            sendEffect(EditFlashcardUiEffect.ShowMessage(R.string.error_delete_card))
        }
    }
}

private const val TAG = "EditFlashcardViewModel"
