package com.emm.hello.newfeatures.capture

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.hello.R
import com.emm.hello.core.audio.SpeechRecognitionError
import com.emm.hello.core.theme.cardMint
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.newfeatures.shared.undoOfferStaysAbove
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val shortWindowLimit: Dp = 480.dp

@Composable
fun CaptureScreen(
    state: CaptureUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val snackbarScope: CoroutineScope = rememberCoroutineScope()
    val micPermissionDeniedMessage: String = stringResource(R.string.mic_permission_denied)
    val dictation: DictationState = rememberDictationState(
        onText = { voiceText -> onIntent(CaptureUiIntent.WordChanged(voiceText)) },
        onPermissionDenied = {
            snackbarScope.launch { snackbarHostState.showSnackbar(micPermissionDeniedMessage) }
        },
    )
    val dictationErrorMessage: String? = dictation.error?.let { stringResource(it.messageRes()) }

    LaunchedEffect(dictationErrorMessage) {
        if (dictationErrorMessage != null) {
            snackbarHostState.showSnackbar(dictationErrorMessage)
            dictation.onClearError()
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cardMint) {
        CaptureContent(
            state = state,
            dictation = dictation,
            snackbarHostState = snackbarHostState,
            onNavigateBack = onNavigateBack,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun CaptureContent(
    state: CaptureUiState,
    dictation: DictationState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val isWindowShort: Boolean = LocalWindowInfo.current.containerDpSize.height < shortWindowLimit

    CaptureFrame {
        if (!isWindowShort) {
            CaptureTop(state = state, onNavigateBack = onNavigateBack, onIntent = onIntent)
        }

        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isWindowShort) {
                    CaptureTop(state = state, onNavigateBack = onNavigateBack, onIntent = onIntent)
                }
                CaptureInputsAndRecents(state = state, dictation = dictation, onIntent = onIntent)
                if (isWindowShort) {
                    Spacer(modifier = Modifier.height(MaterialTheme.spacing.xl))
                    CaptureSaveButton(state = state, onIntent = onIntent)
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bleedHorizontally(MaterialTheme.spacing.xl)
                    .undoOfferStaysAbove(),
            )
        }

        if (!isWindowShort) {
            CaptureSaveButton(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun CaptureInputsAndRecents(
    state: CaptureUiState,
    dictation: DictationState,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val wordFocusRequester: FocusRequester = remember { FocusRequester() }
    val translationFocusRequester: FocusRequester = remember { FocusRequester() }
    val keyboardController: SoftwareKeyboardController? = LocalSoftwareKeyboardController.current
    val newCaptureHighlight: () -> Float = rememberNewCaptureHighlight(
        newestCaptureId = state.newestCaptureId,
        onNewCapture = {
            wordFocusRequester.requestFocus()
            keyboardController?.show()
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xl)) {
        CaptureWordField(
            state = state,
            dictation = dictation,
            wordFocusRequester = wordFocusRequester,
            onMoveToTranslation = { translationFocusRequester.requestFocus() },
            onIntent = onIntent,
        )
        CaptureModeRow(state = state, onIntent = onIntent)
        if (state.isManual) {
            CaptureManualFields(
                state = state,
                translationFocusRequester = translationFocusRequester,
                onIntent = onIntent,
            )
        }
        if (state.recentCaptures.isNotEmpty()) {
            CaptureRecentList(state = state, newCaptureHighlight = newCaptureHighlight, onIntent = onIntent)
        }
    }
}

@Composable
private fun CaptureFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = MaterialTheme.spacing.xl)
            .padding(top = MaterialTheme.spacing.sm, bottom = MaterialTheme.spacing.xl),
        content = content,
    )
}

@Composable
private fun CaptureTop(
    state: CaptureUiState,
    onNavigateBack: () -> Unit,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    Column {
        CaptureHeader(onNavigateBack = onNavigateBack)
        CaptureDeckPicker(state = state, onIntent = onIntent)
    }
}

@Composable
private fun CaptureHeader(onNavigateBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.capture_title).uppercase(),
            fontFamily = schibsted,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            letterSpacing = 0.12.em,
            color = inkSoft,
        )

        Spacer(modifier = Modifier.weight(1f))

        HButton(
            text = stringResource(R.string.capture_done),
            onClick = onNavigateBack,
            variant = HButtonVariant.Text,
        )
    }
}

@Composable
private fun CaptureSaveButton(
    state: CaptureUiState,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    HButton(
        text = stringResource(R.string.capture_save),
        onClick = { onIntent(CaptureUiIntent.Submit) },
        modifier = Modifier.undoOfferStaysAbove(),
        enabled = state.canSubmit,
        isLoading = state.isSaving,
        variant = HButtonVariant.Primary,
        full = true,
    )
}

@StringRes
private fun SpeechRecognitionError.messageRes(): Int {
    return when (this) {
        SpeechRecognitionError.NotHeard -> R.string.speech_error_not_heard
        SpeechRecognitionError.NoConnection -> R.string.speech_error_no_connection
        SpeechRecognitionError.MicrophoneUnavailable -> R.string.speech_error_microphone_unavailable
        SpeechRecognitionError.PermissionMissing -> R.string.speech_error_permission_missing
        SpeechRecognitionError.RecognizerBusy -> R.string.speech_error_recognizer_busy
        SpeechRecognitionError.Unavailable -> R.string.speech_error_unavailable
    }
}
