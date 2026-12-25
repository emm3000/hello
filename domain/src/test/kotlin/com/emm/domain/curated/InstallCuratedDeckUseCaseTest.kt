package com.emm.domain.curated

import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.authoring.sampleWordNote
import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.generation.EvaluationMode
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.GeneratedStudyCard
import com.emm.domain.generation.LevelBand
import com.emm.domain.generation.StudyCardType
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import com.emm.domain.ids.DeckId
import com.emm.domain.validation.DomainValidationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class InstallCuratedDeckUseCaseTest {

    @Test
    fun `installing saves the deck with every note`() = runTest {
        val curatedDeckRepository = FakeCuratedDeckRepository()
        val deck: CuratedDeck = curatedDeck(listOf(firstNote(), secondNote()))
        val useCase: InstallCuratedDeckUseCase = installUseCase(deck, curatedDeckRepository)

        val deckId: DeckId = useCase(CURATED_DECK_ID)

        assertEquals(DeckId.from("curated-test-deck"), deckId)
        val saved: SavedCuratedDeck = curatedDeckRepository.saved.single()
        assertEquals(deck, saved.deck)
        assertEquals(deck.notes.map { it.expression.value }, saved.cards.map { it.flashcard.word })
        assertEquals(listOf(deckId, deckId), saved.cards.map { it.flashcard.deckId })
        assertEquals(deck.notes.map { it.exampleSentence }, saved.cards.map { it.examples.single().text })
    }

    @Test
    fun `an unknown curated id fails and saves nothing`() = runTest {
        val curatedDeckRepository = FakeCuratedDeckRepository()
        val deck: CuratedDeck = curatedDeck(listOf(firstNote(), secondNote()))
        val useCase: InstallCuratedDeckUseCase = installUseCase(deck, curatedDeckRepository)

        assertFailsWith<UnknownCuratedDeckException> { useCase("missing-deck") }

        assertTrue(curatedDeckRepository.saved.isEmpty())
    }

    @Test
    fun `an invalid later note fails and saves nothing`() = runTest {
        val curatedDeckRepository = FakeCuratedDeckRepository()
        val deck: CuratedDeck = curatedDeck(listOf(firstNote(), secondNote().copy(whyUseful = " ")))
        val useCase: InstallCuratedDeckUseCase = installUseCase(deck, curatedDeckRepository)

        assertFailsWith<DomainValidationException> { useCase(CURATED_DECK_ID) }

        assertTrue(curatedDeckRepository.saved.isEmpty())
    }
}

private const val CURATED_DECK_ID = "test-deck"

private fun installUseCase(
    deck: CuratedDeck,
    curatedDeckRepository: CuratedDeckRepository,
): InstallCuratedDeckUseCase {
    return InstallCuratedDeckUseCase(
        catalog = FakeCuratedDeckCatalog(listOf(deck)),
        curatedDeckRepository = curatedDeckRepository,
        validateGeneratedLearningNoteUseCase = ValidateGeneratedLearningNoteUseCase(),
        generatedLearningNoteMapper = GeneratedLearningNoteMapper(),
    )
}

private fun curatedDeck(notes: List<GeneratedLearningNote>): CuratedDeck {
    return CuratedDeck(
        id = CURATED_DECK_ID,
        name = "Test deck",
        description = "A curated deck for tests.",
        tags = listOf("test"),
        levelBand = LevelBand.A1_A2,
        notes = notes,
    )
}

private fun firstNote(): GeneratedLearningNote = sampleWordNote()

private fun secondNote(): GeneratedLearningNote {
    return sampleWordNote().copy(
        noteId = "note-2",
        expression = "lend".toExpression(),
        intendedMeaningEs = "prestar".toIntendedMeaningEs(),
        exampleSentence = "Can you lend me your pen?",
        exampleTranslation = "Puedes prestarme tu lapicero?",
        cards = listOf(
            GeneratedStudyCard(
                cardId = "card-3",
                cardType = StudyCardType.Recognition,
                prompt = "lend",
                expectedAnswer = "prestar",
                evaluationMode = EvaluationMode.FlexibleText,
            ),
            GeneratedStudyCard(
                cardId = "card-4",
                cardType = StudyCardType.Production,
                prompt = "Como dices prestar en ingles?",
                expectedAnswer = "lend",
                evaluationMode = EvaluationMode.Exact,
            ),
        ),
    )
}

private data class SavedCuratedDeck(val deck: CuratedDeck, val cards: List<CreateFlashcardWithExamplesInput>)

private class FakeCuratedDeckRepository : CuratedDeckRepository {

    val saved: MutableList<SavedCuratedDeck> = mutableListOf()

    override suspend fun saveUnlessInstalled(deck: CuratedDeck, cards: List<CreateFlashcardWithExamplesInput>) {
        saved += SavedCuratedDeck(deck, cards)
    }
}
