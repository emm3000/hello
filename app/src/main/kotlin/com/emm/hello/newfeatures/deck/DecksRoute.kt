package com.emm.hello.newfeatures.deck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.emm.hello.navigation.Navigator
import com.emm.hello.newfeatures.store.StoreRoute
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object DecksRoute : NavKey

@Composable
fun DecksDestination(navigator: Navigator) {
    val vm: DecksViewModel = koinViewModel()
    val uiState: DecksUiState by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.effect.collect { effect ->
            when (effect) {
                is DecksUiEffect.OpenDeckForm -> navigator.navigateTo(NewDeckRoute(effect.deckId))
                DecksUiEffect.OpenStore -> navigator.navigateTo(StoreRoute)
            }
        }
    }

    DecksScreen(
        state = uiState,
        onBack = navigator::goBack,
        onIntent = vm::onIntent,
    )
}
