package com.emm.domain.curated

import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.ids.DeckId
import com.emm.domain.validation.requireValid

class InstallCuratedDeckUseCase(
    private val catalog: CuratedDeckCatalog,
    private val curatedDeckRepository: CuratedDeckRepository,
    private val validateGeneratedLearningNoteUseCase: ValidateGeneratedLearningNoteUseCase,
    private val generatedLearningNoteMapper: GeneratedLearningNoteMapper,
) {

    suspend operator fun invoke(curatedDeckId: String): DeckId {
        val deck: CuratedDeck = catalog.decks().firstOrNull { it.id == curatedDeckId }
            ?: throw UnknownCuratedDeckException(curatedDeckId)

        val cards: List<CreateFlashcardWithExamplesInput> =
            deck.notes.map { note -> toValidCard(deck.installedDeckId, note) }

        curatedDeckRepository.saveUnlessInstalled(deck, cards)

        return deck.installedDeckId
    }

    private fun toValidCard(deckId: DeckId, note: GeneratedLearningNote): CreateFlashcardWithExamplesInput {
        validateGeneratedLearningNoteUseCase(note).requireValid()

        return CreateFlashcardWithExamplesInput(
            flashcard = generatedLearningNoteMapper.toCreateFlashcardInput(deckId = deckId, note = note),
            examples = generatedLearningNoteMapper.toExamples(note),
        )
    }
}
