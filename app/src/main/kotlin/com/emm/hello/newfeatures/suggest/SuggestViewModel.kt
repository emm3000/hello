package com.emm.hello.newfeatures.suggest

import androidx.lifecycle.viewModelScope
import com.emm.domain.authoring.CaptureFlashcardUseCase
import com.emm.domain.deck.Deck
import com.emm.domain.deck.ObserveCaptureDecksUseCase
import com.emm.domain.generation.GenerationCredits
import com.emm.domain.generation.GenerationCreditsRepository
import com.emm.domain.generation.isFreshAt
import com.emm.domain.ids.DeckId
import com.emm.domain.suggestion.MarkSuggestedWordsSeenUseCase
import com.emm.domain.suggestion.ObserveSuggestedWordsUseCase
import com.emm.domain.suggestion.SuggestedWord
import com.emm.domain.suggestion.SuggestedWordsRefresher
import com.emm.domain.suggestion.SuggestionRefreshStatus
import com.emm.domain.suggestion.WordSuggestions
import com.emm.domain.time.Clock
import com.emm.domain.validation.DomainValidationException
import com.emm.domain.validation.IssueCode
import com.emm.hello.R
import com.emm.hello.core.mvi.MviViewModel
import com.emm.hello.logging.logError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SuggestViewModel(
    private val observeSuggestedWords: ObserveSuggestedWordsUseCase,
    private val refresher: SuggestedWordsRefresher,
    private val captureFlashcardUseCase: CaptureFlashcardUseCase,
    private val observeCaptureDecks: ObserveCaptureDecksUseCase,
    private val credits: GenerationCreditsRepository,
    private val clock: Clock,
    private val markSuggestedWordsSeen: MarkSuggestedWordsSeenUseCase,
) : MviViewModel<SuggestUiState, SuggestUiIntent, SuggestUiEffect>(
    initialState = SuggestUiState(),
) {

    init {
        refresher.ensure()
        observeSuggestions()
    }

    override fun onIntent(intent: SuggestUiIntent) {
        when (intent) {
            SuggestUiIntent.Retry -> refresher.refresh()
            is SuggestUiIntent.WordToggled -> toggleWord(intent.word)
            SuggestUiIntent.AddSelected -> handleAddSelected()
            SuggestUiIntent.BackClicked -> sendEffect(SuggestUiEffect.NavigateBack)
        }
    }

    private fun observeSuggestions() = viewModelScope.launch {
        combine(observeSuggestedWords(), refresher.status, credits.observe(), ::Triple)
            .collect { (pool, status, generationCredits) ->
                render(pool, status, generationCredits)
            }
    }

    private fun render(
        pool: WordSuggestions?,
        status: SuggestionRefreshStatus,
        generationCredits: GenerationCredits?,
    ) {
        val words: List<SuggestedWord> = pool?.words.orEmpty()
        val hasWords: Boolean = words.isNotEmpty()
        if (status is SuggestionRefreshStatus.Failed) {
            logError(TAG, "refresh:error ${status.error.message}", status.error)
        }
        if (hasWords && pool?.firstSeenAt == null) markSeen()
        val remaining: Int? = generationCredits?.takeIf { it.isFreshAt(clock.now()) }?.remaining
        setState {
            copy(
                isLoading = !hasWords && status.isDecisionPending(),
                loadFailure = if (hasWords) null else status.toLoadFailure(),
                situation = pool?.situation.orEmpty(),
                words = words,
                selectedWords = selectedWords.filterTo(mutableSetOf()) { selected ->
                    words.any { it.word == selected }
                },
                creditsRemaining = remaining,
            )
        }
    }

    // The user asked for nothing and already sees the words, so a failure is only logged. Uncaught, it would close the app while they read.
    @Suppress("TooGenericExceptionCaught")
    private fun markSeen(): Job = viewModelScope.launch {
        try {
            markSuggestedWordsSeen()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            logError(TAG, "markSeen:error ${error.message}", error)
        }
    }

    private fun toggleWord(word: String) {
        val current: SuggestUiState = currentState
        if (word in current.selectedWords) {
            setState { copy(selectedWords = selectedWords - word) }
            return
        }
        val remaining: Int? = current.creditsRemaining
        if (remaining != null && !current.canSelectMore) {
            sendEffect(dailyCapMessage(remaining))
            return
        }
        setState { copy(selectedWords = selectedWords + word) }
    }

    private fun dailyCapMessage(remaining: Int): SuggestUiEffect.ShowMessage = when (remaining) {
        0 -> SuggestUiEffect.ShowMessage(R.string.suggest_daily_cap_none)
        1 -> SuggestUiEffect.ShowMessage(R.string.suggest_daily_cap_one)
        else -> SuggestUiEffect.ShowMessage(R.string.suggest_daily_cap_other, remaining.toString())
    }

    // The chosen words stay selected and the user is asked to try again. Uncaught, adding them would close the app.
    @Suppress("TooGenericExceptionCaught")
    private fun handleAddSelected() = viewModelScope.launch {
        val current: SuggestUiState = currentState
        if (!current.canAdd) return@launch

        setState { copy(isAdding = true) }
        try {
            addSelectedWords(current)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            logError(TAG, "addSelected:error ${error.message}", error)
            sendEffect(SuggestUiEffect.ShowMessage(R.string.suggest_error_add))
        } finally {
            setState { copy(isAdding = false) }
        }
    }

    private suspend fun addSelectedWords(current: SuggestUiState) {
        val deck: Deck? = observeCaptureDecks().first().target
        if (deck == null) {
            sendEffect(SuggestUiEffect.ShowMessage(R.string.suggest_error_no_deck))
            return
        }

        val selectedWords: List<SuggestedWord> = current.words.filter { it.word in current.selectedWords }
        val savedIds: MutableList<String> = mutableListOf()
        try {
            selectedWords.forEach { word -> captureOrSkip(deck.id, word)?.let(savedIds::add) }
        } finally {
            enrich(savedIds.toList())
        }

        if (savedIds.isEmpty()) {
            reportAllWordsAlreadyKnown()
        } else {
            reportWordsAdded()
        }
    }

    private fun enrich(flashcardIds: List<String>) {
        if (flashcardIds.isEmpty()) return
        sendEffect(SuggestUiEffect.EnqueueEnrichment(flashcardIds))
    }

    private fun reportAllWordsAlreadyKnown() {
        setState { copy(selectedWords = emptySet()) }
        sendEffect(SuggestUiEffect.ShowMessage(R.string.suggest_all_known))
    }

    private fun reportWordsAdded() {
        sendEffect(SuggestUiEffect.ShowMessage(R.string.suggest_added))
        sendEffect(SuggestUiEffect.NavigateBack)
    }

    private suspend fun captureOrSkip(deckId: DeckId, suggestedWord: SuggestedWord): String? {
        return try {
            captureFlashcardUseCase(
                deckId = deckId,
                word = suggestedWord.word,
                translation = suggestedWord.translation,
            ).value
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (validation: DomainValidationException) {
            if (validation.isDuplicate()) null else throw validation
        }
    }
}

private fun SuggestionRefreshStatus.isDecisionPending(): Boolean =
    this is SuggestionRefreshStatus.Idle || this is SuggestionRefreshStatus.Running

private fun SuggestionRefreshStatus.toLoadFailure(): SuggestLoadFailure? = when (this) {
    SuggestionRefreshStatus.Idle,
    SuggestionRefreshStatus.Running,
    SuggestionRefreshStatus.Completed,
    -> null
    SuggestionRefreshStatus.Offline -> SuggestLoadFailure.Offline
    is SuggestionRefreshStatus.CreditsExhausted -> SuggestLoadFailure.CreditsExhausted(resetAt)
    is SuggestionRefreshStatus.Failed -> SuggestLoadFailure.Technical
}

private const val TAG = "SuggestViewModel"

private fun DomainValidationException.isDuplicate(): Boolean =
    issues.any { it.code == IssueCode.DuplicateWordInDeck }
