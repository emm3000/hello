package com.emm.hello.newfeatures.study

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.time.Clock
import com.emm.hello.core.audio.AudioState
import com.emm.hello.core.theme.HelloTheme
import java.time.Instant

@PreviewLightDark
@Composable
private fun StudyScreenRecognitionFrontPreview() {
    StudyScreenWithState(
        state = StudyUiState(
            isLoading = false,
            currentItem = recognitionItem(),
            reviewedCount = 3,
            totalCount = 10,
        ),
    )
}

@PreviewLightDark
@Composable
private fun StudyScreenDonePreview() {
    StudyScreenWithState(
        state = StudyUiState(
            isLoading = false,
            sessionFinished = true,
            reviewedCount = 10,
            knewCount = 8,
            forgotCount = 2,
            totalCount = 10,
            moreNewCards = 5,
        ),
    )
}

@PreviewLightDark
@Composable
private fun StudyScreenEmptyPreview() {
    StudyScreenWithState(state = StudyUiState(isLoading = false))
}

@Composable
private fun StudyScreenWithState(state: StudyUiState) {
    HelloTheme {
        StudyScreen(
            state = state,
            audioState = AudioState(),
            onIntent = {},
            onSpeak = { _, _ -> },
            onStopSpeech = {},
        )
    }
}

private fun recognitionItem(): StudySessionItem {
    val clock: Clock = Clock { Instant.parse("2026-05-04T12:30:45Z") }
    return StudySessionItem(
        flashcardId = "1".toFlashcardId(),
        review = FsrsCard.new("1".toFlashcardId(), clock),
        word = "Serendipity",
        phonetic = "/ˌserənˈdɪpɪti/",
        meaning = "The occurrence of events by chance in a happy way",
        translation = "Casualidad afortunada",
        direction = StudyDirection.RECOGNITION,
    )
}
