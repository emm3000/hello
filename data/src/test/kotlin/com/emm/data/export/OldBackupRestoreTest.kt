package com.emm.data.export

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OldBackupRestoreTest {

    @Test
    fun `an old backup with the examples and reviews of deleted cards restores every live row`() = runTest {
        val phone = TestPhone()

        phone.restore(oldBackup("v1.11.2-with-deleted-cards.json")).getOrThrow()

        assertEquals(listOf("live-deck"), phone.column("Deck", "id"))
        assertEquals(listOf("live-card"), phone.column("Flashcard", "id"))
        assertEquals(listOf("An example of live-card."), phone.column("FlashcardExample", "text"))
        assertEquals(listOf("tag of deleted-deck", "tag of live-deck"), phone.column("Tag", "name"))
        assertEquals(listOf("live-deck"), phone.column("DeckTag", "deckId"))
        assertEquals(listOf("live-card"), phone.column("ReviewEvent", "flashcardId"))
        assertEquals(listOf("live-card"), phone.column("ReviewProjection", "flashcardId"))
    }

    @Test
    fun `a live card whose deleted deck is not in an old backup comes back`() = runTest {
        val phone = TestPhone()

        phone.restore(oldBackup("v1.11.2-with-card-in-deleted-deck.json")).getOrThrow()

        val libraryCardIds: List<String> = phone.db.flashcardQueries.libraryFlashcards().executeAsList().map { it.id }
        val liveDeckIds: List<String> = phone.db.deckQueries.all().executeAsList().map { it.id }
        assertEquals(setOf("live-card", "undone-card"), libraryCardIds.toSet())
        assertEquals(listOf("live-deck"), liveDeckIds)
        assertEquals(listOf("live-card", "undone-card"), phone.column("FlashcardExample", "flashcardId"))
        assertEquals(listOf("live-card", "undone-card"), phone.column("ReviewProjection", "flashcardId"))
    }

    @Test
    fun `a backup without the event of a live card's schedule fails and keeps the old data`() = runTest {
        val backup: String = oldBackup("v1.11.2-with-deleted-cards.json")
            .replaceFirst("\"sourceEventId\": \"", "\"sourceEventId\": \"missing-")

        assertRestoreFailsAndKeepsOldData(backup)
    }

    @Test
    fun `a backup without the tag of a live deck fails and keeps the old data`() = runTest {
        val backup: String = oldBackup("v1.11.2-with-deleted-cards.json")
            .replaceFirst("\"tagId\": \"", "\"tagId\": \"missing-")

        assertRestoreFailsAndKeepsOldData(backup)
    }

    private suspend fun assertRestoreFailsAndKeepsOldData(backup: String) {
        val phone = TestPhone()
        phone.createDeck("own-deck")
        phone.createReviewedCard("own-card", deckId = "own-deck")
        val rowsBefore: Map<String, List<List<String?>>> = phone.everyRow()

        val result: Result<Unit> = phone.restore(backup)

        assertTrue(result.isFailure)
        assertEquals(rowsBefore, phone.everyRow())
    }

    private fun oldBackup(name: String): String =
        checkNotNull(javaClass.getResource("/backup/$name")) { "No backup named $name" }.readText()
}
