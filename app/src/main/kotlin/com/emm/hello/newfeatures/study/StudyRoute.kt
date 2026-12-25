package com.emm.hello.newfeatures.study

import android.content.Context
import android.content.res.Resources
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.emm.hello.core.audio.AudioState
import com.emm.hello.core.audio.TextToSpeechManager
import com.emm.hello.navigation.Navigator
import com.emm.hello.newfeatures.capture.CaptureRoute
import com.emm.hello.newfeatures.suggest.SuggestRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

/**
 * Study session target.
 *
 * [deckId] null means "study all cards due today across every deck" (the global Today CTA).
 * A non-null [deckId] studies only that deck (no surface offers this yet).
 */
@Serializable
data class StudyRoute(val deckId: String? = null, val extraNewCards: Int = 0) : NavKey {
    companion object {
        /**
         * Sentinel passed to Koin/[StudyViewModel] for the all-decks session, since Koin parameter
         * injection ([parametersOf]) resolves a non-null [String]. The route layer keeps [deckId]
         * nullable; [StudyDestination] normalizes null to this sentinel before injection.
         */
        const val ALL_DUE_DECKS: String = "__all_due_decks__"
    }
}

@Composable
fun StudyDestination(navigator: Navigator, deckId: String?, extraNewCards: Int) {
    val vm: StudyViewModel = koinViewModel(
        parameters = { parametersOf(deckId ?: StudyRoute.ALL_DUE_DECKS, extraNewCards) }
    )
    val uiState: StudyUiState by vm.state.collectAsStateWithLifecycle()
    val context: Context = LocalContext.current
    val resources: Resources = LocalResources.current
    val textToSpeech: TextToSpeechManager = koinInject()
    val speakingUtteranceId: String? by textToSpeech.speakingUtteranceId.collectAsStateWithLifecycle()
    val isTtsReady: Boolean by textToSpeech.isReady.collectAsStateWithLifecycle()

    DisposableEffect(textToSpeech) {
        textToSpeech.init()
        onDispose { textToSpeech.stop() }
    }

    LaunchedEffect(Unit) {
        vm.effect.collect { effect ->
            when (effect) {
                StudyUiEffect.NavigateBack -> navigator.goBack()
                StudyUiEffect.NavigateToCapture -> navigator.navigateTo(CaptureRoute)
                StudyUiEffect.NavigateToSuggest -> navigator.navigateTo(SuggestRoute)
                is StudyUiEffect.ShowMessage -> {
                    Toast.makeText(context, resources.getString(effect.messageRes), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    StudyScreen(
        state = uiState,
        audioState = AudioState(speakingUtteranceId = speakingUtteranceId, isTtsReady = isTtsReady),
        onIntent = vm::onIntent,
        onSpeak = textToSpeech::speak,
        onStopSpeech = textToSpeech::stop,
    )
}
