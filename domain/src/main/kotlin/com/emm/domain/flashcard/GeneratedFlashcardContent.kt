package com.emm.domain.flashcard

import com.emm.domain.ids.FlashcardId

data class GeneratedFlashcardContent(
    val flashcardId: FlashcardId,
    val word: String,
    val meaning: String,
    val translation: String,
    val phonetic: String,
    val partOfSpeech: String,
    val noteType: String,
    val noteSummary: String,
    val register: String,
    val levelBand: String,
    val learningDomain: String,
    val lemma: String,
    val whyUseful: String,
    val usagePattern: String,
    val irregularForms: List<String>,
    val collocations: List<String>,
    val commonMistake: String,
    val confusableWith: List<String>,
    val clozeSentence: String,
    val sourceContext: String,
    val warnings: List<String>,
    val examples: List<Example>,
)
