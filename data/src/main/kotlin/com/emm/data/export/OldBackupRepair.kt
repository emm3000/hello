package com.emm.data.export

// Up to v1.11.2 the export left out the deleted cards and decks but kept the rows that point to them, and
// the foreign keys refuse those rows. Users still hold such files, so a restore repairs these two cases only.
internal fun BackupEnvelope.repairOldExport(): BackupEnvelope =
    withoutRowsOfDeletedCards().withDeletedDecksOfLiveCards()

private fun BackupEnvelope.withoutRowsOfDeletedCards(): BackupEnvelope {
    val cardIds: Set<String> = flashcards.map(FlashcardDto::id).toSet()
    return copy(
        examples = examples.filter { example -> example.flashcardId in cardIds },
        reviewEvents = reviewEvents.filter { event -> event.flashcardId in cardIds },
        reviewProjections = reviewProjections.filter { projection -> projection.flashcardId in cardIds },
    )
}

private fun BackupEnvelope.withDeletedDecksOfLiveCards(): BackupEnvelope {
    val deckIds: Set<String> = decks.map(DeckDto::id).toSet()
    val missingDeckIds: Set<String> = flashcards.map(FlashcardDto::deckId).toSet() - deckIds
    return copy(decks = decks + missingDeckIds.map { deckId -> deletedDeck(deckId, deletedAt = exportedAt) })
}

private fun deletedDeck(id: String, deletedAt: Long): DeckDto = DeckDto(
    id = id,
    name = "",
    description = null,
    createdAt = deletedAt,
    updatedAt = deletedAt,
    deletedAt = deletedAt,
)
