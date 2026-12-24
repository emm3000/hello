package com.emm.hello.newfeatures.card

import android.content.res.Resources
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.emm.hello.navigation.Navigator
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Serializable
data class EditFlashcardRoute(val cardId: String, val deckId: String) : NavKey

@Composable
fun EditFlashcardDestination(navigator: Navigator, cardId: String, deckId: String) {
    val vm: EditFlashcardViewModel = koinViewModel(
        parameters = { parametersOf(cardId) }
    )

    val uiState by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources: Resources = LocalResources.current

    LaunchedEffect(Unit) {
        vm.effect.collect { effect ->
            when (effect) {
                EditFlashcardUiEffect.NavigateBack -> navigator.goBack()
                EditFlashcardUiEffect.FlashcardDeleted -> {
                    navigator.goBackPast(CardDetailRoute(cardId = cardId, deckId = deckId))
                }
                is EditFlashcardUiEffect.ShowMessage -> {
                    Toast.makeText(context, resources.getString(effect.messageRes), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    EditFlashcardScreen(
        state = uiState,
        onIntent = vm::onIntent,
    )
}
