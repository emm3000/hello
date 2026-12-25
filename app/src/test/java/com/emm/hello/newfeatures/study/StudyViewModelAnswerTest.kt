package com.emm.hello.newfeatures.study

import app.cash.turbine.test
import com.emm.domain.flashcard.FlashcardReviewRepository
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsParameters
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.study.DailyNewCardLimit
import com.emm.domain.study.DailyNewCardLimitRepository
import com.emm.domain.study.GetStudySessionUseCase
import com.emm.domain.study.ReviewGrade
import com.emm.domain.study.ScheduleFlashcardReviewUseCase
import com.emm.domain.study.StudyFlashcard
import com.emm.domain.study.StudySessionRepository
import com.emm.domain.study.StudyStatsRepository
import com.emm.domain.time.Clock
import com.emm.hello.MainDispatcherRule
import com.emm.hello.analytics.FakeProductAnalytics
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelAnswerTest {

    private val fixedClock = Clock { Instant.parse("2026-05-04T12:30:45Z") }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `a second answer while the first is being saved is ignored`() = runTest {
        val reviewRepo = SlowFlashcardReviewRepo()
        val viewModel = makeViewModel(reviewRepo)
        advanceUntilIdle()
        val answer: StudyUiIntent = viewModel.answerForCardOnScreen()

        viewModel.onIntent(answer)
        viewModel.onIntent(answer)
        advanceUntilIdle()

        assertThat(viewModel.state.value.reviewedCount).isEqualTo(1)
        viewModel.gradeUntilFinished { advanceUntilIdle() }
        assertThat(reviewRepo.savedWords).containsExactlyElementsIn(sessionWords)
    }

    @Test
    fun `the next card can be graded as soon as it shows`() = runTest {
        val reviewRepo = SlowFlashcardReviewRepo()
        val viewModel = makeViewModel(reviewRepo)
        advanceUntilIdle()

        viewModel.state.map { it.currentItem }.distinctUntilChanged().test {
            repeat(sessionWords.size) {
                viewModel.onIntent(StudyUiIntent.ReviewAnswered(awaitItem(), ReviewGrade.GOOD))
            }
            assertThat(awaitItem()).isNull()
        }

        assertThat(reviewRepo.savedWords).containsExactlyElementsIn(sessionWords)
    }

    @Test
    fun `a late answer for the card before is ignored`() = runTest {
        val reviewRepo = SlowFlashcardReviewRepo()
        val viewModel = makeViewModel(reviewRepo)
        advanceUntilIdle()
        val answer: StudyUiIntent = viewModel.answerForCardOnScreen()

        viewModel.onIntent(answer)
        advanceUntilIdle()
        viewModel.onIntent(answer)
        advanceUntilIdle()

        assertThat(viewModel.state.value.reviewedCount).isEqualTo(1)
        viewModel.gradeUntilFinished { advanceUntilIdle() }
        assertThat(reviewRepo.savedWords).containsExactlyElementsIn(sessionWords)
    }

    private fun StudyViewModel.answerForCardOnScreen(): StudyUiIntent =
        StudyUiIntent.ReviewAnswered(state.value.currentItem, ReviewGrade.GOOD)

    private fun StudyViewModel.gradeUntilFinished(awaitSave: () -> Unit) {
        while (!state.value.sessionFinished) {
            onIntent(answerForCardOnScreen())
            awaitSave()
        }
    }

    private fun makeViewModel(reviewRepo: FlashcardReviewRepository): StudyViewModel = StudyViewModel(
        deckId = StudyRoute.ALL_DUE_DECKS,
        extraNewCards = 0,
        getStudySessionUseCase = GetStudySessionUseCase(
            studySessionRepository = FakeStudySessionRepo(sessionWords.map(::studyFlashcard)),
            studyStatsRepository = NothingStudiedStatsRepo(),
            dailyNewCardLimitRepository = DefaultDailyNewCardLimitRepo(),
            clock = fixedClock,
            zone = ZoneOffset.UTC,
            random = Random(seed = 42),
        ),
        scheduleFlashcardReviewUseCase = ScheduleFlashcardReviewUseCase(fixedClock, FsrsParameters.DEFAULT),
        flashcardReviewRepository = reviewRepo,
        productAnalytics = FakeProductAnalytics(),
    )

    private fun studyFlashcard(word: String): StudyFlashcard = StudyFlashcard(
        flashcardId = word.toFlashcardId(),
        word = word,
        phonetic = "",
        meaning = "",
        translation = "",
        review = FsrsCard.new(word.toFlashcardId(), fixedClock),
        studyCards = emptyList(),
    )

    private class SlowFlashcardReviewRepo : FlashcardReviewRepository {
        val savedWords: MutableList<String> = mutableListOf()

        override fun all(): Flow<List<FsrsCard>> = emptyFlow()

        override suspend fun update(card: FsrsCard, grade: ReviewGrade) {
            delay(SAVE_DURATION_MS)
            savedWords += card.flashcardId.value
        }
    }

    private class FakeStudySessionRepo(private val cards: List<StudyFlashcard>) : StudySessionRepository {
        override suspend fun sessionToday(deckId: DeckId): List<StudyFlashcard> = cards
        override suspend fun sessionTodayAllDecks(): List<StudyFlashcard> = cards
        override suspend fun countDueFlashcards(nowMillis: Long): Long = error("not used")
    }

    private class NothingStudiedStatsRepo : StudyStatsRepository {
        override suspend fun countDistinctCardsStudiedToday(): Int = 0
        override suspend fun countReviewsDue(now: Instant): Int = 0
        override suspend fun countNewCards(): Int = 0
        override suspend fun countCardsFirstReviewedIn(start: Instant, endExclusive: Instant): Int = 0
        override suspend fun countCardsDueThisWeek(): Int = 0
        override suspend fun countCardsDueInRange(startMillis: Long, endMillis: Long): Int = 0
        override suspend fun findNextReviewAtAfter(millis: Long): Long? = null
        override suspend fun findReviewTimestampsDescending(): List<Long> = emptyList()
    }

    private class DefaultDailyNewCardLimitRepo : DailyNewCardLimitRepository {
        override fun get(): DailyNewCardLimit = DailyNewCardLimit.DEFAULT
        override fun set(limit: DailyNewCardLimit): Unit = error("not used")
    }
}

private val sessionWords: List<String> = listOf("a", "b", "c")
private const val SAVE_DURATION_MS: Long = 20
