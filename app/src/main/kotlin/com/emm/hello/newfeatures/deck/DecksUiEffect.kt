package com.emm.hello.newfeatures.deck

import com.emm.hello.core.mvi.MviEffect

sealed interface DecksUiEffect : MviEffect {
    data class OpenDeckForm(val deckId: String?) : DecksUiEffect
    data object OpenStore : DecksUiEffect
}
