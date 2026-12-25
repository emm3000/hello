package com.emm.domain.authoring

import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.ids.toDeckId
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratedLearningNoteMapperTest {

    private val mapper = GeneratedLearningNoteMapper()

    @Test
    fun `toCreateFlashcardInput normalizes expression meaning and definition`() {
        val input = mapper.toCreateFlashcardInput(
            deckId = "deck-1".toDeckId(),
            note = sampleWordNote().copy(
                expression = "  Borrow   ".toExpression(),
                intendedMeaningEs = "  pedir   prestado  ".toIntendedMeaningEs(),
                simpleDefinitionEn = "  to   take something   and return it later  ".toDefinitionEn(),
            ),
        )

        assertEquals("Borrow", input.word)
        assertEquals("pedir prestado", input.translation)
        assertEquals("to take something and return it later", input.meaning)
    }

    @Test
    fun `toExamples returns main example when example sentence present`() {
        val examples = mapper.toExamples(sampleWordNote())

        assertEquals(1, examples.size)
        assertEquals("learning-note-example", examples.first().exampleId)
        assertEquals("main", examples.first().type)
    }

    @Test
    fun `toExamples returns empty list when example sentence blank`() {
        val examples = mapper.toExamples(sampleWordNote().copy(exampleSentence = ""))

        assertEquals(0, examples.size)
    }
}
