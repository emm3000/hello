package com.emm.domain.generation

import com.emm.domain.flashcard.DefinitionEn
import com.emm.domain.flashcard.Expression
import com.emm.domain.flashcard.IntendedMeaningEs
import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.validation.IssueCode
import com.emm.domain.validation.ValidationIssue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeneratedLearningNoteCoreFieldsPolicyTest {

    private val policy = GeneratedLearningNoteCoreFieldsPolicy()

    @Test
    fun `collectIssues returns missing note id error`() {
        val issues = policy.collectIssues(
            sampleWordNote().copy(
                noteId = "",
            )
        )

        assertTrue(issues.any { it.code == IssueCode.MissingNoteId })
    }

    @Test
    fun `collectIssues returns missing cards and quality checks`() {
        val issues = policy.collectIssues(
            sampleWordNote().copy(
                cards = emptyList(),
                qualityChecks = emptyList(),
            )
        )

        assertTrue(issues.any { it.code == IssueCode.MissingCards })
        assertTrue(issues.any { it.code == IssueCode.MissingQualityChecks })
    }

    @Test
    fun `collectIssues lists every missing core field in order`() {
        val issues = policy.collectIssues(
            sampleWordNote().copy(
                noteId = " ",
                expression = blankExpression(),
                intendedMeaningEs = blankIntendedMeaningEs(),
                simpleDefinitionEn = blankDefinitionEn(),
                whyUseful = " ",
                exampleSentence = " ",
                exampleTranslation = " ",
                cards = emptyList(),
                qualityChecks = emptyList(),
            )
        )

        assertEquals(
            listOf(
                ValidationIssue.Error(IssueCode.MissingNoteId, "noteId"),
                ValidationIssue.Error(IssueCode.MissingExpression, "expression"),
                ValidationIssue.Error(IssueCode.MissingIntendedMeaning, "intendedMeaningEs"),
                ValidationIssue.Error(IssueCode.MissingDefinition, "simpleDefinitionEn"),
                ValidationIssue.Error(IssueCode.MissingWhyUseful, "whyUseful"),
                ValidationIssue.Error(IssueCode.MissingExampleSentence, "exampleSentence"),
                ValidationIssue.Error(IssueCode.MissingExampleTranslation, "exampleTranslation"),
                ValidationIssue.Error(IssueCode.MissingCards, "cards"),
                ValidationIssue.Error(IssueCode.MissingQualityChecks, "qualityChecks"),
            ),
            issues,
        )
    }

    // The factories of these three types reject blank text, so only their boxing function can build a blank one.
    private fun blankExpression(): Expression = boxBlank(Expression::class.java)

    private fun blankIntendedMeaningEs(): IntendedMeaningEs = boxBlank(IntendedMeaningEs::class.java)

    private fun blankDefinitionEn(): DefinitionEn = boxBlank(DefinitionEn::class.java)

    private fun <T> boxBlank(valueClass: Class<T>): T =
        valueClass.cast(valueClass.getMethod("box-impl", String::class.java).invoke(null, " "))

    private fun sampleWordNote(): GeneratedLearningNote {
        return GeneratedLearningNote(
            noteId = "note-1",
            noteType = LearningNoteType.Word,
            expression = "borrow".toExpression(),
            intendedMeaningEs = "pedir prestado".toIntendedMeaningEs(),
            simpleDefinitionEn = "to take something and return it later".toDefinitionEn(),
            partOfSpeech = PartOfSpeechTag.Verb,
            register = RegisterPreference.Neutral,
            levelBand = LevelBand.A1_A2,
            domain = LearningDomain.DailyLife,
            whyUseful = "Sirve para hablar de prestamos.",
            exampleSentence = "Can I borrow your pen?",
            exampleTranslation = "Puedo pedirte prestado tu lapicero?",
            cards = listOf(
                GeneratedStudyCard(
                    cardId = "card-rec",
                    cardType = StudyCardType.Recognition,
                    prompt = "borrow",
                    expectedAnswer = "pedir prestado",
                    evaluationMode = EvaluationMode.FlexibleText,
                )
            ),
            qualityChecks = listOf(
                GeneratedNoteQualityCheck(
                    code = GeneratedNoteQualityCode.SingleMeaning,
                    passed = true,
                    message = "ok",
                )
            ),
        )
    }
}
