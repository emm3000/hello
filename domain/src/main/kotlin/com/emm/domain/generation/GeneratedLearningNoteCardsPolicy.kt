package com.emm.domain.generation

import com.emm.domain.text.lowercaseRoot
import com.emm.domain.validation.IssueCode
import com.emm.domain.validation.ValidationIssue

class GeneratedLearningNoteCardsPolicy {

    fun collectIssues(note: GeneratedLearningNote): CardsValidationResult {
        val errors = mutableListOf<ValidationIssue.Error>()
        val warnings = mutableListOf<ValidationIssue.Warning>()

        val activeCards = note.cards.filter { it.isActive }
        if (activeCards.isEmpty()) {
            errors += ValidationIssue.Error(
                code = IssueCode.NoActiveCards,
                field = "cards",
            )
        }

        if (activeCards.size > MAX_RECOMMENDED_ACTIVE_CARDS) {
            warnings += ValidationIssue.Warning(
                code = IssueCode.TooManyActiveCards,
                field = "cards",
            )
        }

        val duplicatedActiveCards: Map<String, GeneratedStudyCard> = activeCards
            .groupBy { "${it.prompt.normalizeForComparison()}::${it.expectedAnswer.normalizeForComparison()}" }
            .filterValues { it.size > 1 }
            .values
            .flatten()
            .associateBy { it.cardId }

        note.cards.forEach { card ->
            errors += cardErrors(card)
            warnings += cardWarnings(card, duplicatedActiveCards)
        }

        return CardsValidationResult(errors = errors, warnings = warnings)
    }

    private fun cardErrors(card: GeneratedStudyCard): List<ValidationIssue.Error> = buildList {
        val cardField: String = "cards[${card.cardId}]"
        if (card.prompt.isBlank()) {
            add(ValidationIssue.Error(IssueCode.EmptyCardPrompt, field = "$cardField.prompt"))
        }
        if (card.expectedAnswer.isBlank()) {
            add(ValidationIssue.Error(IssueCode.EmptyCardAnswer, field = "$cardField.expectedAnswer"))
        }
        if (card.promptMatchesAnswer()) {
            add(ValidationIssue.Error(IssueCode.CardPromptMatchesAnswer, field = "$cardField.expectedAnswer"))
        }
    }

    private fun cardWarnings(
        card: GeneratedStudyCard,
        duplicatedActiveCards: Map<String, GeneratedStudyCard>,
    ): List<ValidationIssue.Warning> = buildList {
        val cardField: String = "cards[${card.cardId}]"
        val isRepeatOfAnotherActiveCard: Boolean = card.isActive && duplicatedActiveCards.containsKey(card.cardId)
        if (isRepeatOfAnotherActiveCard) {
            add(ValidationIssue.Warning(IssueCode.DuplicateActiveCard, field = "$cardField.duplicate"))
        }
        if (card.isAnswerTooLongToRecall()) {
            add(ValidationIssue.Warning(IssueCode.AnswerTooLongForRecall, field = "$cardField.expectedAnswer"))
        }
        if (!card.isActive) {
            add(ValidationIssue.Warning(IssueCode.InactiveCard, field = "$cardField.active"))
        }
    }

    private fun GeneratedStudyCard.promptMatchesAnswer(): Boolean =
        prompt.isNotBlank() &&
            expectedAnswer.isNotBlank() &&
            prompt.normalizeForComparison() == expectedAnswer.normalizeForComparison()

    private fun GeneratedStudyCard.isAnswerTooLongToRecall(): Boolean =
        expectedAnswer.wordCountForRecall() > MAX_RECOMMENDED_ANSWER_WORDS

    private fun String.normalizeForComparison(): String {
        return trim().lowercaseRoot().replace("\\s+".toRegex(), " ")
    }

    private fun String.wordCountForRecall(): Int {
        if (isBlank()) return 0
        return trim().split("\\s+".toRegex()).size
    }

    private companion object {
        const val MAX_RECOMMENDED_ACTIVE_CARDS = 4
        const val MAX_RECOMMENDED_ANSWER_WORDS = 8
    }
}

data class CardsValidationResult(
    val errors: List<ValidationIssue.Error>,
    val warnings: List<ValidationIssue.Warning>,
)
