package com.emm.hello.newfeatures.deck

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.hello.core.theme.HelloTheme

@PreviewLightDark
@Composable
private fun NewDeckCreatePreview() {
    HelloTheme {
        NewDeckScreen(
            state = NewDeckUiState(
                name = "",
                description = "",
                tags = emptyList(),
                formMode = DeckFormMode.Create,
            ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun NewDeckEditPreview() {
    HelloTheme {
        NewDeckScreen(
            state = NewDeckUiState(
                name = "Vocabulario editorial",
                description = "Palabras curadas para probar el detalle.",
                tags = listOf("inglés", "editorial"),
                formMode = DeckFormMode.Edit("deck-1"),
            ),
        )
    }
}
