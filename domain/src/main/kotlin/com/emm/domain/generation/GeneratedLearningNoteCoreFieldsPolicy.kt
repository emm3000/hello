package com.emm.domain.generation

import com.emm.domain.validation.IssueCode
import com.emm.domain.validation.ValidationIssue

class GeneratedLearningNoteCoreFieldsPolicy {

    fun collectIssues(note: GeneratedLearningNote): List<ValidationIssue.Error> = listOfNotNull(
        errorIfBlank(note.noteId, IssueCode.MissingNoteId, field = "noteId"),
        errorIfBlank(note.whyUseful, IssueCode.MissingWhyUseful, field = "whyUseful"),
        errorIfBlank(note.exampleSentence, IssueCode.MissingExampleSentence, field = "exampleSentence"),
        errorIfBlank(note.exampleTranslation, IssueCode.MissingExampleTranslation, field = "exampleTranslation"),
        errorIfEmpty(note.cards, IssueCode.MissingCards, field = "cards"),
        errorIfEmpty(note.qualityChecks, IssueCode.MissingQualityChecks, field = "qualityChecks"),
    )

    private fun errorIfBlank(value: String, code: IssueCode, field: String): ValidationIssue.Error? =
        if (value.isBlank()) ValidationIssue.Error(code = code, field = field) else null

    private fun errorIfEmpty(values: List<Any>, code: IssueCode, field: String): ValidationIssue.Error? =
        if (values.isEmpty()) ValidationIssue.Error(code = code, field = field) else null
}
