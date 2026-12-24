package com.emm.hello.newfeatures.shared

import android.content.Context
import android.content.res.Resources
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.hello.R
import com.emm.hello.core.theme.spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun UndoOfferHost(content: @Composable () -> Unit) {
    val viewModel: UndoOfferViewModel = koinViewModel()
    val state: UndoOfferUiState by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val obstacles: UndoOfferObstacles = remember { UndoOfferObstacles() }
    val context: Context = LocalContext.current
    val resources: Resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is UndoOfferUiEffect.ShowMessage ->
                    Toast.makeText(context, resources.getString(effect.messageRes), Toast.LENGTH_LONG).show()
            }
        }
    }

    state.currentOffer?.let { offer ->
        ShowUndoOffer(offer = offer, snackbarHostState = snackbarHostState, onIntent = viewModel::onIntent)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(localUndoOfferObstacles provides obstacles, content = content)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .imePadding()
                .padding(bottom = MaterialTheme.spacing.xl)
                .placeUndoOfferAbove(obstacles),
        )
    }
}

@Composable
private fun ShowUndoOffer(
    offer: UndoEvent,
    snackbarHostState: SnackbarHostState,
    onIntent: (UndoOfferUiIntent) -> Unit,
) {
    val message: String = offer.message()
    val undoLabel: String = stringResource(R.string.undo_action_label)

    LaunchedEffect(offer) {
        val result: SnackbarResult = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Long,
        )
        when (result) {
            SnackbarResult.ActionPerformed -> onIntent(UndoOfferUiIntent.UndoClicked(offer))
            SnackbarResult.Dismissed -> onIntent(UndoOfferUiIntent.OfferExpired(offer))
        }
    }
}

@Composable
private fun UndoEvent.message(): String = when (this) {
    is UndoEvent.CardDeleted -> stringResource(R.string.undo_card_deleted_message)
    is UndoEvent.DeckDeleted -> stringResource(R.string.undo_deck_deleted_message, deckName)
}
