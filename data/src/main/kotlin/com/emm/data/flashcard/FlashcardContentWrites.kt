package com.emm.data.flashcard

import com.emm.data.FlashcardQueries
import com.emm.data.HelloDb
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.GeneratedFlashcardContent
import java.util.UUID
import kotlinx.serialization.json.Json

internal fun FlashcardQueries.writeGeneratedContent(content: GeneratedFlashcardContent, json: Json, now: Long) {
    replaceContent(
        word = content.word,
        meaning = content.meaning,
        translation = content.translation,
        phonetic = content.phonetic,
        partOfSpeech = content.partOfSpeech,
        type = content.noteType,
        note = content.noteSummary,
        register = content.register,
        levelBand = content.levelBand,
        domain = content.learningDomain,
        lemma = content.lemma,
        whyUseful = content.whyUseful,
        usagePattern = content.usagePattern,
        irregularFormsJson = json.encodeToString(content.irregularForms),
        collocationsJson = json.encodeToString(content.collocations),
        commonMistake = content.commonMistake,
        confusableWithJson = json.encodeToString(content.confusableWith),
        clozeSentence = content.clozeSentence,
        sourceContext = content.sourceContext,
        warningsJson = json.encodeToString(content.warnings),
        updatedAt = now,
        id = content.flashcardId.value,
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
