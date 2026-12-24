package com.emm.hello.newfeatures.study

import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.time.Clock
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class StudyStageTest {

    private val clock: Clock = Clock { Instant.parse("2026-05-04T12:30:45Z") }

    private val item = StudySessionItem(
        flashcardId = "go".toFlashcardId(),
        review = FsrsCard.new("go".toFlashcardId(), clock),
        word = "go",
        phonetic = "",
        meaning = "",
        translation = "ir",
        direction = StudyDirection.RECOGNITION,
    )

    @Test
    fun `loading wins over an error, a finished session and a missing item`() {
        val state = StudyUiState(
            isLoading = true,
            loadError = StudyLoadError.SessionLoadFailed,
            sessionFinished = true,
            currentItem = null,
        )

        assertThat(state.stageOn(CardFace.Front)).isEqualTo(StudyStage.Loading)
    }

    @Test
    fun `a load error wins over a finished session`() {
        val state = StudyUiState(
            isLoading = false,
            loadError = StudyLoadError.SessionLoadFailed,
            sessionFinished = true,
        )

        assertThat(state.stageOn(CardFace.Front)).isEqualTo(StudyStage.Error)
    }

    @Test
    fun `a finished session wins over a missing item`() {
        val state = StudyUiState(isLoading = false, sessionFinished = true, currentItem = null)

        assertThat(state.stageOn(CardFace.Front)).isEqualTo(StudyStage.Done)
    }

    @Test
    fun `a session without an item is Empty`() {
        val state = StudyUiState(isLoading = false, currentItem = null)

        assertThat(state.stageOn(CardFace.Front)).isEqualTo(StudyStage.Empty)
    }

    @Test
    fun `an item on its front face is Recall`() {
        val state = StudyUiState(isLoading = false, currentItem = item)

        assertThat(state.stageOn(CardFace.Front)).isEqualTo(StudyStage.Recall)
    }

    @Test
    fun `an item on its back face is Grade`() {
        val state = StudyUiState(isLoading = false, currentItem = item)

        assertThat(state.stageOn(CardFace.Back)).isEqualTo(StudyStage.Grade)
    }
}
