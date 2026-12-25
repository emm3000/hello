package com.emm.domain.curated

import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput

interface CuratedDeckRepository {

    suspend fun saveUnlessInstalled(deck: CuratedDeck, cards: List<CreateFlashcardWithExamplesInput>)
}
