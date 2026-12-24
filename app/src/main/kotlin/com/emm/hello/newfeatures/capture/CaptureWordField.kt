package com.emm.hello.newfeatures.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.emm.hello.R
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HFieldVariant
import com.emm.hello.core.ui.HInput

@Composable
internal fun CaptureWordField(
    state: CaptureUiState,
    dictation: DictationState,
    wordFocusRequester: FocusRequester,
    onMoveToTranslation: () -> Unit,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val bringIntoViewRequester: BringIntoViewRequester = remember { BringIntoViewRequester() }

    FocusFieldOnError(
        rejectionCount = state.wordRejectionCount,
        focusRequester = wordFocusRequester,
        bringIntoViewRequester = bringIntoViewRequester,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        HInput(
            modifier = Modifier
                .weight(1f)
                .bringIntoViewRequester(bringIntoViewRequester)
                .focusRequester(wordFocusRequester),
            value = state.word,
            onValueChange = { onIntent(CaptureUiIntent.WordChanged(it)) },
            placeholder = stringResource(R.string.capture_placeholder),
            errorMessage = state.wordErrorRes?.let { stringResource(it) },
            variant = HFieldVariant.Underline,
            keyboardOptions = KeyboardOptions(
                imeAction = if (state.isManual) ImeAction.Next else ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(
                onNext = { onMoveToTranslation() },
                onSend = { onIntent(CaptureUiIntent.Submit) },
            ),
        )

        MicButton(
            isListening = dictation.isListening,
            level = dictation.level,
            onClick = dictation.onToggle,
        )
    }
}
