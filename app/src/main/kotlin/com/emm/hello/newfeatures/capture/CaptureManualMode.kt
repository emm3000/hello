package com.emm.hello.newfeatures.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import com.emm.hello.R
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.core.ui.HFieldVariant
import com.emm.hello.core.ui.HInput

@Composable
internal fun CaptureModeRow(
    state: CaptureUiState,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                if (state.isManual) R.string.capture_mode_manual_label else R.string.capture_mode_ai_label,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = inkSoft,
        )

        Spacer(modifier = Modifier.weight(1f))

        HButton(
            onClick = { onIntent(CaptureUiIntent.ManualModeSelected(!state.isManual)) },
            variant = HButtonVariant.Text,
            enabled = !state.isSaving,
        ) {
            Text(
                text = stringResource(
                    if (state.isManual) R.string.capture_mode_ai_action else R.string.capture_mode_manual_action,
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

@Composable
internal fun CaptureManualFields(
    state: CaptureUiState,
    translationFocusRequester: FocusRequester,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val meaningFocusRequester: FocusRequester = remember { FocusRequester() }
    val translationBringIntoViewRequester: BringIntoViewRequester = remember { BringIntoViewRequester() }

    FocusFieldOnError(
        rejectionCount = state.translationRejectionCount,
        focusRequester = translationFocusRequester,
        bringIntoViewRequester = translationBringIntoViewRequester,
    )

    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg)) {
        HInput(
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(translationBringIntoViewRequester)
                .focusRequester(translationFocusRequester),
            value = state.translation,
            onValueChange = { onIntent(CaptureUiIntent.TranslationChanged(it)) },
            label = stringResource(R.string.capture_manual_translation_label),
            placeholder = stringResource(R.string.capture_manual_translation_placeholder),
            errorMessage = state.translationErrorRes?.let { stringResource(it) },
            variant = HFieldVariant.Underline,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { meaningFocusRequester.requestFocus() }),
        )

        HInput(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(meaningFocusRequester),
            value = state.meaning,
            onValueChange = { onIntent(CaptureUiIntent.MeaningChanged(it)) },
            label = stringResource(R.string.capture_manual_meaning_label),
            placeholder = stringResource(R.string.capture_manual_meaning_placeholder),
            variant = HFieldVariant.Underline,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onIntent(CaptureUiIntent.Submit) }),
        )
    }
}
