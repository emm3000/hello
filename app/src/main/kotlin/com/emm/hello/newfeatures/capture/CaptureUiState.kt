package com.emm.hello.newfeatures.capture

import androidx.annotation.StringRes
import com.emm.domain.deck.Deck
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.hello.core.mvi.MviState

data class CaptureUiState(
    val word: String = "",
    val targetDeck: Deck? = null,
    val decks: List<Deck> = emptyList(),
    val isDeckPickerOpen: Boolean = false,
    val isSaving: Boolean = false,
    val savedCaptures: List<RecentCapture> = emptyList(),
    val isOnline: Boolean = true,
    val isManual: Boolean = false,
    val translation: String = "",
    val meaning: String = "",
    @StringRes val wordErrorRes: Int? = null,
    @StringRes val translationErrorRes: Int? = null,
    val wordRejectionCount: Int = 0,
    val translationRejectionCount: Int = 0,
) : MviState {

    val recentCaptures: List<RecentCapture>
        get() = savedCaptures.filterNot { capture -> capture.isDeleted }

    val newestCaptureId: FlashcardId?
        get() = savedCaptures.firstOrNull()?.flashcardId

    val canSubmit: Boolean
        get() = word.isNotBlank() &&
            targetDeck != null &&
            !isSaving &&
            (!isManual || translation.isNotBlank())
}

data class RecentCapture(
    val flashcardId: FlashcardId,
    val deckId: DeckId,
    val word: String,
    val status: EnrichmentStatus,
    val failure: EnrichmentFailure? = null,
    val isDeleted: Boolean = false,
) {

    @get:StringRes
    val failureReasonRes: Int?
        get() {
            if (status != EnrichmentStatus.FAILED) return null
            val cause: EnrichmentFailureCause = failure?.cause ?: EnrichmentFailureCause.Technical
            return cause.captureReasonRes()
        }
}
