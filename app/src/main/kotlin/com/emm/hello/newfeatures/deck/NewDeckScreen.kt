package com.emm.hello.newfeatures.deck

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.metadata
import com.emm.hello.core.theme.pageBackground
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HAlertDialog
import com.emm.hello.core.ui.HIconButton

@Composable
fun NewDeckScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    state: NewDeckUiState = NewDeckUiState(),
    onIntent: (NewDeckUiIntent) -> Unit = {},
) {
    val focusManager: FocusManager = LocalFocusManager.current
    val labels: NewDeckLabels = labelsFor(state.formMode)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = pageBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding(),
        ) {
            NewDeckTopBar(
                title = stringResource(labels.topLabel),
                actionLabel = stringResource(labels.actionLabel),
                actionEnabled = state.isValid && !state.isLoading,
                onClose = onNavigateBack,
                onAction = {
                    focusManager.clearFocus()
                    onIntent(NewDeckUiIntent.Submit)
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MaterialTheme.spacing.screenGutter)
                    .padding(top = 6.dp, bottom = MaterialTheme.spacing.xxl),
            ) {
                Text(
                    text = stringResource(labels.headline),
                    style = MaterialTheme.typography.displayMedium,
                    color = ink,
                )

                Spacer(Modifier.height(28.dp))

                DeckForm(state = state, onIntent = onIntent)
            }
        }
    }

    if (state.isDeleteConfirmationVisible) {
        DeleteDeckConfirmation(onIntent = onIntent)
    }
}

@Composable
private fun NewDeckTopBar(
    title: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onClose: () -> Unit,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = MaterialTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HIconButton(
            icon = Icons.Default.Close,
            contentDescription = stringResource(R.string.new_deck_close_content_description),
            onClick = onClose,
            buttonSize = 44.dp,
        )

        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.metadata,
            color = inkMuted,
            modifier = Modifier.weight(1f),
        )

        val actionColor = if (actionEnabled) ink else inkMuted
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.titleSmall,
            color = actionColor,
            modifier = Modifier
                .padding(end = 6.dp)
                .then(if (actionEnabled) Modifier.clickable(onClick = onAction) else Modifier)
                .padding(horizontal = 10.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun DeleteDeckConfirmation(onIntent: (NewDeckUiIntent) -> Unit) {
    HAlertDialog(
        title = stringResource(R.string.delete_deck_title),
        description = stringResource(R.string.delete_deck_description),
        icon = Icons.Outlined.Delete,
        confirmText = stringResource(R.string.delete),
        cancelText = stringResource(R.string.cancel),
        isDangerous = true,
        onConfirm = { onIntent(NewDeckUiIntent.ConfirmDeleteDeck) },
        onDismiss = { onIntent(NewDeckUiIntent.DismissDeleteDeck) },
    )
}

private class NewDeckLabels(
    @StringRes val topLabel: Int,
    @StringRes val headline: Int,
    @StringRes val actionLabel: Int,
)

private fun labelsFor(formMode: DeckFormMode): NewDeckLabels = when (formMode) {
    DeckFormMode.Create -> NewDeckLabels(
        topLabel = R.string.new_deck_top_label,
        headline = R.string.new_deck_headline,
        actionLabel = R.string.new_deck_action_create,
    )

    is DeckFormMode.Edit -> NewDeckLabels(
        topLabel = R.string.edit_deck_top_label,
        headline = R.string.edit_deck_headline,
        actionLabel = R.string.new_deck_action_save,
    )
}
