package com.emm.hello.newfeatures.card

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.audio.AudioState
import com.emm.hello.core.theme.cardHueFor
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HAlertDialog
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.core.ui.HDropdownMenu
import com.emm.hello.core.ui.HIconButton
import com.emm.hello.core.ui.HLoadingSpinner
import com.emm.hello.core.ui.HMenuItem
import com.emm.hello.core.ui.HTopBar

@Composable
fun FlashcardDetailScreen(
    state: FlashcardDetailUiState,
    onIntent: (FlashcardDetailUiIntent) -> Unit,
    modifier: Modifier = Modifier,
    onSpeak: (String, String) -> Unit = { _, _ -> },
    onStopSpeech: () -> Unit = {},
    audioState: AudioState = AudioState(),
) {
    val hue: Color = cardHueFor(state.flashcard.id.value)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = hue,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            HTopBar(
                onBack = { onIntent(FlashcardDetailUiIntent.BackClicked) },
                actions = { DetailActions(onIntent = onIntent) },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = MaterialTheme.spacing.screenGutter)
                    .padding(bottom = 24.dp),
            ) {
                if (state.isLoading) {
                    LoadingBody(modifier = Modifier.weight(1f))
                } else {
                    CardBody(
                        flashcard = state.flashcard,
                        failedEnrichment = state.failedEnrichment,
                        onIntent = onIntent,
                        onSpeak = onSpeak,
                        onStopSpeech = onStopSpeech,
                        audioState = audioState,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (state.isDeleteConfirmationVisible) {
        HAlertDialog(
            title = stringResource(R.string.delete_flashcard_title),
            description = stringResource(R.string.delete_flashcard_description),
            confirmText = stringResource(R.string.delete),
            cancelText = stringResource(R.string.cancel),
            isDangerous = true,
            onConfirm = { onIntent(FlashcardDetailUiIntent.ConfirmDeleteFlashcard) },
            onDismiss = { onIntent(FlashcardDetailUiIntent.DismissDeleteFlashcard) },
        )
    }
}

@Composable
private fun DetailActions(onIntent: (FlashcardDetailUiIntent) -> Unit) {
    var isMenuExpanded: Boolean by remember { mutableStateOf(false) }

    HButton(
        text = stringResource(R.string.edit),
        onClick = { onIntent(FlashcardDetailUiIntent.EditFlashcard) },
        variant = HButtonVariant.Text,
    )

    Box {
        HIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.more_options),
            onClick = { isMenuExpanded = true },
            buttonSize = 44.dp,
        )
        HDropdownMenu(
            expanded = isMenuExpanded,
            onDismissRequest = { isMenuExpanded = false },
            items = listOf(
                HMenuItem(
                    label = stringResource(R.string.delete),
                    onClick = {
                        isMenuExpanded = false
                        onIntent(FlashcardDetailUiIntent.DeleteFlashcard)
                    },
                    isDestructive = true,
                ),
            ),
        )
    }
}

@Composable
private fun LoadingBody(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        HLoadingSpinner(color = ink)
    }
}
