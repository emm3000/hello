package com.emm.data.flashcard

import com.emm.data.FlashcardQueries
import com.emm.domain.flashcard.CreateFlashcardInput
import kotlinx.serialization.json.Json

internal fun FlashcardQueries.insertCard(cardId: String, input: CreateFlashcardInput, json: Json, now: Long) {
    val artifactEncoder = LearningNoteArtifactEncoder(json)

    create(
        id = cardId,
        deckId = input.deckId.value,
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
        capturedInput = input.capturedInput,
        warningsJson = json.encodeToString(input.warnings),
        studyCardsJson = artifactEncoder.encodeStudyCards(input.studyCards),
        qualityChecksJson = artifactEncoder.encodeQualityChecks(input.qualityChecks),
        enrichmentStatus = input.enrichmentStatus.name,
        createdAt = now,
        updatedAt = now,
        deletedAt = null,
    )
}
