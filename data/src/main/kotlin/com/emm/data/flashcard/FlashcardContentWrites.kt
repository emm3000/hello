package com.emm.data.flashcard

import com.emm.data.FlashcardQueries
import com.emm.data.HelloDb
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.UpdateFlashcardInput
import java.util.UUID
import kotlinx.serialization.json.Json

internal fun FlashcardQueries.updateContent(input: UpdateFlashcardInput, json: Json, now: Long) {
    update(
        word = input.word,
        meaning = input.meaning,
        translation = input.translation,
        phonetic = input.phonetic,
        partOfSpeech = input.partOfSpeech,
        type = input.noteType,
        note = input.noteSummary,
        register = input.register,
        levelBand = input.levelBand,
        domain = input.learningDomain,
        lemma = input.lemma,
        whyUseful = input.whyUseful,
        usagePattern = input.usagePattern,
        irregularFormsJson = json.encodeToString(input.irregularForms),
        collocationsJson = json.encodeToString(input.collocations),
        commonMistake = input.commonMistake,
        confusableWithJson = json.encodeToString(input.confusableWith),
        clozeSentence = input.clozeSentence,
        sourceContext = input.sourceContext,
        warningsJson = json.encodeToString(input.warnings),
        updatedAt = now,
        id = input.flashcardId.value,
    )
}

internal fun FlashcardQueries.markEnriched(flashcardId: String, now: Long) {
    setEnrichmentStatus(
        enrichmentStatus = EnrichmentStatus.ENRICHED.name,
        enrichmentFailureReason = null,
        enrichmentFailureCode = null,
        updatedAt = now,
        id = flashcardId,
    )
}

internal fun HelloDb.replaceExamples(examples: List<Example>, flashcardId: String, now: Long) {
    flashcardQueries.softDeleteExamplesByFlashcard(now = now, flashcardId = flashcardId)
    examples.forEach { example ->
        flashcardExampleQueries.insert(
            id = UUID.randomUUID().toString(),
            flashcardId = flashcardId,
            text = example.text,
            translation = example.translation,
            type = example.type,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
        )
    }
}
