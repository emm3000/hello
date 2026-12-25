package com.emm.hello.newfeatures.suggest

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.domain.suggestion.SuggestedWord
import com.emm.hello.core.theme.HelloTheme

@PreviewLightDark
@Composable
private fun SuggestScreenPreview() {
    HelloTheme {
        SuggestScreen(
            state = SuggestUiState(
                isLoading = false,
                situation = "At a coffee shop",
                words = listOf(
                    SuggestedWord(word = "receipt", translation = "recibo"),
                    SuggestedWord(word = "borrow", translation = "prestar"),
                    SuggestedWord(word = "napkin", translation = "servilleta"),
                ),
                selectedWords = setOf("receipt"),
            ),
            onIntent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SuggestScreenLoadingPreview() {
    HelloTheme {
        SuggestScreen(state = SuggestUiState(isLoading = true), onIntent = {})
    }
}

@PreviewLightDark
@Composable
private fun SuggestScreenErrorPreview() {
    HelloTheme {
        SuggestScreen(state = SuggestUiState(isLoading = false, loadFailed = true), onIntent = {})
    }
}

@PreviewLightDark
@Composable
private fun SuggestScreenOfflinePreview() {
    HelloTheme {
        SuggestScreen(state = SuggestUiState(isLoading = false, isOffline = true), onIntent = {})
    }
}

@PreviewLightDark
@Composable
private fun SuggestScreenEmptyPreview() {
    HelloTheme {
        SuggestScreen(
            state = SuggestUiState(isLoading = false, situation = "At a coffee shop"),
            onIntent = {},
        )
    }
}
