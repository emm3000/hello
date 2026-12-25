package com.emm.domain.flashcard

import com.emm.domain.ids.FlashcardId

data class UpdateFlashcardInput(
    val flashcardId: FlashcardId,
    val word: String? = null,
    val meaning: String? = null,
    val translation: String? = null,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val exampleText: String? = null,
    val exampleTranslation: String? = null,
) {

    val hasBlankWord: Boolean
        get() = word != null && word.isBlank()

    val hasChangedTranslationOrMeaning: Boolean
        get() = translation != null || meaning != null

    val hasChangedExample: Boolean
        get() = exampleText != null || exampleTranslation != null
}
