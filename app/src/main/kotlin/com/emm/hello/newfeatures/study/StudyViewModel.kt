package com.emm.hello.newfeatures.study

import androidx.lifecycle.viewModelScope
import com.emm.domain.flashcard.FlashcardReviewRepository
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.ids.toDeckId
import com.emm.domain.study.EXTRA_NEW_CARDS_PER_REQUEST
import com.emm.domain.study.GetStudySessionUseCase
import com.emm.domain.study.ReviewGrade
import com.emm.domain.study.ScheduleFlashcardReviewUseCase
import com.emm.domain.study.StudySession
import com.emm.hello.R
import com.emm.hello.analytics.ExtraNewCardsSource
import com.emm.hello.analytics.ProductAnalytics
import com.emm.hello.analytics.ProductEvent
import com.emm.hello.analytics.StudyScope
import com.emm.hello.core.mvi.MviViewModel
import com.emm.hello.logging.logError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

class StudyViewModel(
    deckId: String,
    extraNewCards: Int,
    private val getStudySessionUseCase: GetStudySessionUseCase,
    private val scheduleFlashcardReviewUseCase: ScheduleFlashcardReviewUseCase,
    private val flashcardReviewRepository: FlashcardReviewRepository,
    private val productAnalytics: ProductAnalytics,
) : MviViewModel<StudyUiState, StudyUiIntent, StudyUiEffect>(
    initialState = StudyUiState(),
) {

    private val deckId: String? = deckId.takeUnless { it == StudyRoute.ALL_DUE_DECKS }

    private val initialExtraNewCards: Int = extraNewCards

    private val studyItemsForToday: ArrayDeque<StudySessionItem> = ArrayDeque()

    private var sessionExtraNewCards: Int = 0

    private var isSavingAnswer: Boolean = false

    init {
        loadSession(initialExtraNewCards)
    }

    // The user sees the error screen with its Retry button. Uncaught, opening Study would close the app.
    @Suppress("TooGenericExceptionCaught")
    private fun loadSession(extraNewCards: Int = 0) = viewModelScope.launch {
        studyItemsForToday.clear()
        sessionExtraNewCards = extraNewCards
        setState {
            copy(
                isLoading = true,
                loadError = null,
                reviewedCount = 0,
                knewCount = 0,
                forgotCount = 0,
                sessionFinished = false,
                moreNewCards = 0,
            )
        }
        try {
            val session: StudySession = fetchSession(extraNewCards)
            val items: List<StudySessionItem> = session.cards.map { it.toStudySessionItem() }
            studyItemsForToday.addAll(items)
            setState {
                copy(
                    isLoading = false,
                    totalCount = items.size,
                    moreNewCards = minOf(session.heldBackNewCards, EXTRA_NEW_CARDS_PER_REQUEST),
                )
            }
            showNextCard()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logError(TAG, "loadSession:error ${e.message}", e)
            setState { copy(isLoading = false, loadError = StudyLoadError.SessionLoadFailed) }
        }
    }

    private suspend fun fetchSession(extraNewCards: Int): StudySession =
        getStudySessionUseCase(deckId?.toDeckId(), extraNewCards)

    private fun showNextCard() {
        val nextItem = studyItemsForToday.removeFirstOrNull()
        setState { copy(currentItem = nextItem) }
        val state = currentState
        if (nextItem == null && state.totalCount > 0 && !state.sessionFinished) {
            setState { copy(sessionFinished = true) }
            trackSessionCompleted(currentState)
        }
    }

    private fun trackSessionCompleted(state: StudyUiState) {
        productAnalytics.track(
            ProductEvent.StudySessionCompleted(
                reviewed = state.reviewedCount,
                knew = state.knewCount,
                forgot = state.forgotCount,
                scope = if (deckId == null) StudyScope.ALL else StudyScope.DECK,
                isExtra = sessionExtraNewCards > 0,
            )
        )
    }

    override fun onIntent(intent: StudyUiIntent) {
        when (intent) {
            StudyUiIntent.CreateCardClicked -> sendEffect(StudyUiEffect.NavigateToCapture)
            StudyUiIntent.GetNewWordsClicked -> sendEffect(StudyUiEffect.NavigateToSuggest)
            StudyUiIntent.StudyMoreClicked -> studyMore()
            StudyUiIntent.RetryLoad -> retryLoad()
            StudyUiIntent.ExitClicked -> sendEffect(StudyUiEffect.NavigateBack)
            is StudyUiIntent.ReviewAnswered -> processReviewAnswer(
                item = intent.item,
                grade = intent.reviewGrade,
            )
        }
    }

    private fun retryLoad() {
        if (currentState.isLoading) return
        loadSession(initialExtraNewCards)
    }

    private fun studyMore() {
        val hasOpenSession: Boolean = currentState.isLoading || currentState.currentItem != null
        if (hasOpenSession) return
        productAnalytics.track(ProductEvent.ExtraNewCardsRequested(ExtraNewCardsSource.SESSION_END))
        loadSession(EXTRA_NEW_CARDS_PER_REQUEST)
    }

    private fun processReviewAnswer(item: StudySessionItem?, grade: ReviewGrade) {
        val isCardOnScreen: Boolean = item?.flashcardId == currentState.currentItem?.flashcardId
        if (item == null || !isCardOnScreen || isSavingAnswer) return
        isSavingAnswer = true
        viewModelScope.launch {
            val isSaved: Boolean = try {
                saveAnswer(item, grade)
            } finally {
                isSavingAnswer = false
            }
            if (!isSaved) return@launch
            setState { tallied(grade) }
            showNextCard()
        }
    }

    // The card stays on screen with a message and the user can grade it again. Uncaught, the error would close the app.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun saveAnswer(item: StudySessionItem, grade: ReviewGrade): Boolean = try {
        val newCard: FsrsCard = scheduleFlashcardReviewUseCase(
            card = item.review,
            grade = grade,
            flashcardId = item.flashcardId,
        )
        flashcardReviewRepository.update(newCard, grade)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        logError(TAG, "saveAnswer:error ${e.message}", e)
        sendEffect(StudyUiEffect.ShowMessage(R.string.study_error_save_answer))
        false
    }
}

private fun StudyUiState.tallied(grade: ReviewGrade): StudyUiState = when (grade) {
    ReviewGrade.AGAIN -> copy(reviewedCount = reviewedCount + 1, forgotCount = forgotCount + 1)
    ReviewGrade.HARD,
    ReviewGrade.GOOD,
    ReviewGrade.EASY -> copy(reviewedCount = reviewedCount + 1, knewCount = knewCount + 1)
}

private const val TAG = "StudyViewModel"
