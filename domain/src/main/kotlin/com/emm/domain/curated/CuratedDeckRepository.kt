package com.emm.domain.curated

import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.Example

interface CuratedDeckRepository {

    suspend fun saveUnlessInstalled(deck: CuratedDeck, cards: List<CuratedCard>)
}

data class CuratedCard(
    val flashcard: CreateFlashcardInput,
    val examples: List<Example>,
)
