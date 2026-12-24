package com.emm.hello.newfeatures.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.domain.time.SystemClock
import com.emm.hello.core.theme.HelloTheme

@PreviewLightDark
@Composable
private fun FlashcardDetailScreenPreview() {
    HelloTheme {
        FlashcardDetailScreen(
            state = FlashcardDetailUiState(
                flashcard = Flashcard.empty(SystemClock).copy(
                    word = "aesthetic",
                    meaning = "concerned with beauty or the appreciation of beauty",
                    translation = "estético",
                    phonetic = "/esˈθetɪk/",
                    partOfSpeech = "adjective",
                    examples = listOf(
                        Example(
                            exampleId = "e1",
                            text = "The new building has a strong aesthetic.",
                            translation = "El nuevo edificio tiene una estética muy marcada.",
                            type = "usage",
                        ),
                    ),
                ),
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}
