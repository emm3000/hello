package com.emm.hello.newfeatures.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.hello.core.theme.HelloTheme

@PreviewLightDark
@Composable
private fun EditFlashcardScreenPreview() {
    HelloTheme {
        EditFlashcardScreen(
            state = EditFlashcardUiState(
                flashcardId = "card-1",
                isLoading = false,
                word = "aesthetic",
                translation = "estético",
                exampleText = "The building has a strong aesthetic.",
                exampleTranslation = "El edificio tiene una estética marcada.",
                partOfSpeech = "adjective",
                phonetic = "/esˈθetɪk/",
            ),
            onIntent = {},
        )
    }
}
