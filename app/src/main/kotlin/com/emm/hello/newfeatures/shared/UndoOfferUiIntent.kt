package com.emm.hello.newfeatures.shared

import com.emm.hello.core.mvi.MviIntent

sealed interface UndoOfferUiIntent : MviIntent {
    data class UndoClicked(val offer: UndoEvent) : UndoOfferUiIntent
    data class OfferExpired(val offer: UndoEvent) : UndoOfferUiIntent
}
