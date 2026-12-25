package com.emm.data.flashcard

import com.emm.data.FlashcardQueries
import com.emm.data.HelloDb
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput
import java.util.UUID
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json

internal fun HelloDb.insertCardsWithExamples(
    cards: List<CreateFlashcardWithExamplesInput>,
    json: Json,
    firstCreatedAt: Long,
    coroutineContext: CoroutineContext,
) {
    cards.forEachIndexed { position, card ->
        // A blocking transaction does not notice cancellation; throwing here rolls the whole deck back.
        coroutineContext.ensureActive()
        // The Library orders by createdAt, so a shared stamp would lose the order of the cards.
        val now: Long = firstCreatedAt + position
        val cardId: String = card.flashcard.id?.value ?: UUID.randomUUID().toString()

        flashcardQueries.insertCard(cardId = cardId, input = card.flashcard, json = json, now = now)
        replaceExamples(examples = card.examples, flashcardId = cardId, now = now)
    }
}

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
