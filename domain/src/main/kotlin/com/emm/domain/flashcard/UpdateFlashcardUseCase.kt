package com.emm.domain.flashcard

class UpdateFlashcardUseCase(
    private val flashcardRepository: FlashcardRepository,
) {

    suspend operator fun invoke(input: UpdateFlashcardInput) {
        require(!input.hasBlankWord) { "Flashcard word must not be blank." }

        flashcardRepository.update(input)
    }
}
