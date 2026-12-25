package com.emm.data.flashcard

import com.emm.data.Flashcard
import com.emm.data.FlashcardQueries

internal fun FlashcardQueries.requireFlashcardNotDeleted(flashcardId: String) {
    val flashcard: Flashcard = findById(flashcardId).executeAsOneOrNull()
        ?: throw NoSuchElementException("Flashcard not found: $flashcardId")
    check(flashcard.deletedAt == null) { "Flashcard already deleted: $flashcardId" }
}
