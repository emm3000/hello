package com.emm.domain.deck

import com.emm.domain.curated.isInstalledCuratedDeck
import com.emm.domain.ids.DeckId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CaptureDeckChoice(
    val candidates: List<Deck>,
    val target: Deck?,
)

class ObserveCaptureDecksUseCase(
    private val deckRepository: DeckRepository,
    private val defaultDeckSelectionRepository: DefaultDeckSelectionRepository,
) {

    operator fun invoke(): Flow<CaptureDeckChoice> = deckRepository.deckWithFlashcardCount().map(::chooseDeck)

    private fun chooseDeck(liveDecks: List<Deck>): CaptureDeckChoice {
        val candidates: List<Deck> = captureCandidates(liveDecks)
        val defaultDeckId: DeckId? = defaultDeckSelectionRepository.getDefaultDeckId()
        val target: Deck? = candidates.find { it.id == defaultDeckId } ?: candidates.minByOrNull(Deck::createdAt)
        return CaptureDeckChoice(candidates = candidates, target = target)
    }

    private fun captureCandidates(liveDecks: List<Deck>): List<Deck> {
        val userDecks: List<Deck> = liveDecks.filterNot { it.id.isInstalledCuratedDeck() }
        return userDecks.ifEmpty { liveDecks }
    }
}
