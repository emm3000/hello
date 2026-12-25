package com.emm.hello.newfeatures.deck

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.core.ui.HInput
import com.emm.hello.core.ui.HTagInput

@Composable
internal fun DeckForm(
    state: NewDeckUiState,
    onIntent: (NewDeckUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        NameField(state = state, onIntent = onIntent)

        Spacer(Modifier.height(MaterialTheme.spacing.lg))

        DescriptionField(description = state.description, onIntent = onIntent)

        Spacer(Modifier.height(MaterialTheme.spacing.lg))

        HTagInput(
            tags = state.tags,
            onTagsChange = { onIntent(NewDeckUiIntent.TagsChanged(it)) },
            label = stringResource(R.string.tags_label),
            supportingText = stringResource(R.string.tags_supporting_text),
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.canDelete) {
            Spacer(Modifier.height(40.dp))
            HButton(
                text = stringResource(R.string.delete_deck_action),
                onClick = { onIntent(NewDeckUiIntent.DeleteDeck) },
                variant = HButtonVariant.Text,
                danger = true,
                full = true,
            )
        }
    }
}

@Composable
private fun NameField(
    state: NewDeckUiState,
    onIntent: (NewDeckUiIntent) -> Unit,
) {
    val focusRequester: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.formMode) {
        if (state.formMode is DeckFormMode.Create) {
            focusRequester.requestFocus()
        }
    }

    HInput(
        value = state.name,
        onValueChange = { onIntent(NewDeckUiIntent.NameChanged(it)) },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        label = stringResource(R.string.deck_name_label),
        placeholder = stringResource(R.string.deck_name_placeholder),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
    )
}

@Composable
private fun DescriptionField(
    description: String,
    onIntent: (NewDeckUiIntent) -> Unit,
) {
    val focusManager: FocusManager = LocalFocusManager.current

    HInput(
        value = description,
        onValueChange = { onIntent(NewDeckUiIntent.DescriptionChanged(it)) },
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.deck_description_label),
        placeholder = stringResource(R.string.deck_description_placeholder),
        supportingText = stringResource(R.string.optional),
        singleLine = false,
        minLines = 3,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() },
        ),
    )
}
