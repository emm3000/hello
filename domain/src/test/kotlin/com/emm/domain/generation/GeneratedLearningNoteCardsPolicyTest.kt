package com.emm.domain.generation

import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.validation.IssueCode
import com.emm.domain.validation.ValidationIssue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeneratedLearningNoteCardsPolicyTest {

    private val policy = GeneratedLearningNoteCardsPolicy()

    @Test
    fun `collectIssues returns no active cards error when all cards inactive`() {
        val result = policy.collectIssues(
            sampleWordNote().copy(
                cards = listOf(
                    recognitionCard().copy(isActive = false),
                    productionCard().copy(isActive = false),
                )
            )
        )

        assertTrue(result.errors.any { it.code == IssueCode.NoActiveCards })
    }

    @Test
    fun `collectIssues returns duplicate active card warning`() {
        val duplicate = productionCard().copy(cardId = "card-prod-2")
        val result = policy.collectIssues(
            sampleWordNote().copy(
                cards = listOf(
                    recognitionCard(),
                    productionCard(),
                    duplicate,
                )
            )
        )

        assertTrue(result.warnings.any { it.code == IssueCode.DuplicateActiveCard })
    }

    @Test
    fun `collectIssues returns prompt equals answer error`() {
        val result = policy.collectIssues(
            sampleWordNote().copy(
                cards = listOf(
                    recognitionCard().copy(prompt = "borrow", expectedAnswer = "borrow"),
                    productionCard(),
                )
            )
        )

        assertTrue(result.errors.any { it.code == IssueCode.CardPromptMatchesAnswer })
    }

    @Test
    fun `collectIssues lists the issues of each card in rule order`() {
        val result = policy.collectIssues(
            sampleWordNote().copy(
                cards = listOf(
                    recognitionCard().copy(cardId = "inactive", expectedAnswer = NINE_WORD_ANSWER, isActive = false),
                    recognitionCard().copy(cardId = "repeated-1", expectedAnswer = NINE_WORD_ANSWER),
                    recognitionCard().copy(cardId = "repeated-2", expectedAnswer = NINE_WORD_ANSWER),
                    recognitionCard().copy(cardId = "given-away", prompt = "  Pedir   PRESTADO "),
                    recognitionCard().copy(cardId = "empty", prompt = " ", expectedAnswer = " "),
                )
            )
        )

        assertEquals(
            listOf(
                ValidationIssue.Error(IssueCode.CardPromptMatchesAnswer, "cards[given-away].expectedAnswer"),
                ValidationIssue.Error(IssueCode.EmptyCardPrompt, "cards[empty].prompt"),
                ValidationIssue.Error(IssueCode.EmptyCardAnswer, "cards[empty].expectedAnswer"),
            ),
            result.errors,
        )
        assertEquals(
            listOf(
                ValidationIssue.Warning(IssueCode.AnswerTooLongForRecall, "cards[inactive].expectedAnswer"),
                ValidationIssue.Warning(IssueCode.InactiveCard, "cards[inactive].active"),
                ValidationIssue.Warning(IssueCode.DuplicateActiveCard, "cards[repeated-1].duplicate"),
                ValidationIssue.Warning(IssueCode.AnswerTooLongForRecall, "cards[repeated-1].expectedAnswer"),
                ValidationIssue.Warning(IssueCode.DuplicateActiveCard, "cards[repeated-2].duplicate"),
                ValidationIssue.Warning(IssueCode.AnswerTooLongForRecall, "cards[repeated-2].expectedAnswer"),
            ),
            result.warnings,
        )
    }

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
                recognitionCard(),
                productionCard(),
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

    private fun recognitionCard(): GeneratedStudyCard {
        return GeneratedStudyCard(
            cardId = "card-rec",
            cardType = StudyCardType.Recognition,
            prompt = "borrow",
            expectedAnswer = "pedir prestado",
            evaluationMode = EvaluationMode.FlexibleText,
        )
    }

    private fun productionCard(): GeneratedStudyCard {
        return GeneratedStudyCard(
            cardId = "card-prod",
            cardType = StudyCardType.Production,
            prompt = "Como dices pedir prestado en ingles?",
            expectedAnswer = "borrow",
            evaluationMode = EvaluationMode.Exact,
        )
    }

    private companion object {
        const val NINE_WORD_ANSWER = "pedir algo prestado para devolverlo un poco mas tarde"
    }
}
