package com.emm.hello.newfeatures.shared

import com.emm.hello.core.mvi.MviState

data class UndoOfferUiState(
    val pendingOffers: List<UndoEvent> = emptyList(),
) : MviState {

    val currentOffer: UndoEvent?
        get() = pendingOffers.firstOrNull()
}
