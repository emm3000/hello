package com.emm.hello.newfeatures.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.hello.core.theme.HelloTheme

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    SettingsScreenWithState(state = SettingsUiState())
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun SettingsScreenBusyPreview() {
    SettingsScreenWithState(state = SettingsUiState(isImporting = true))
}

@Composable
private fun SettingsScreenWithState(state: SettingsUiState) {
    HelloTheme {
        SettingsScreen(
            state = state,
            snackbarHostState = remember { SnackbarHostState() },
            onIntent = {},
            onNavigateBack = {},
            onDecks = {},
        )
    }
}
