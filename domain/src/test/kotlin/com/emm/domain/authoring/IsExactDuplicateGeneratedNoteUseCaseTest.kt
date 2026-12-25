package com.emm.domain.authoring

import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.flashcard.ExactDuplicateKey
import com.emm.domain.flashcard.FlashcardDuplicateRepository
import com.emm.domain.flashcard.Expression
import com.emm.domain.ids.DeckId
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.ids.toDeckId
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsExactDuplicateGeneratedNoteUseCaseTest {

    @Test
    fun `invoke returns true when repository has exact duplicate`() = runTest {
        val repository = DuplicateRepoSpy(exists = true)
        val useCase = IsExactDuplicateGeneratedNoteUseCase(repository)

        val result = useCase(deckId = " deck-1 ".toDeckId(), note = paddedRunNote())

        assertTrue(result)
        assertEquals("deck-1|run|correr|word", repository.lastKey?.canonicalValue)
    }

    @Test
    fun `invoke returns false when repository does not have exact duplicate`() = runTest {
        val repository = DuplicateRepoSpy(exists = false)
        val useCase = IsExactDuplicateGeneratedNoteUseCase(repository)

        val result = useCase(deckId = "deck-1".toDeckId(), note = paddedRunNote())

        assertFalse(result)
    }

    private fun paddedRunNote(): GeneratedLearningNote = sampleWordNote().copy(
        expression = "  RUN  ".toExpression(),
        intendedMeaningEs = "  correr ".toIntendedMeaningEs(),
    )
}

private class DuplicateRepoSpy(
    private val exists: Boolean,
) : FlashcardDuplicateRepository {
    var lastKey: ExactDuplicateKey? = null

    override suspend fun existsExactDuplicate(key: ExactDuplicateKey): Boolean {
        lastKey = key
        return exists
    }

    override suspend fun existsExpressionInDeck(deckId: DeckId, expression: Expression): Boolean = false
}
