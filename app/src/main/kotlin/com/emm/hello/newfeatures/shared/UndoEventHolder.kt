package com.emm.hello.newfeatures.shared

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class UndoEventHolder {

    // No replay: an offer already shown must not come back. A delete is only caught because UndoOfferHost
    // creates the one collector, UndoOfferViewModel, before any screen that can delete.
    private val _events = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<UndoEvent> = _events.asSharedFlow()

    fun tryEmit(event: UndoEvent) {
        _events.tryEmit(event)
    }
}

sealed interface UndoEvent {
    data class DeckDeleted(
        val deckId: String,
        val deletedAt: Long,
        val deckName: String,
    ) : UndoEvent

    data class CardDeleted(
        val flashcardId: String,
        val deletedAt: Long,
    ) : UndoEvent
}
