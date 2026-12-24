package com.emm.hello.newfeatures.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.domain.deck.Deck
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.library.LibraryFlashcard
import com.emm.hello.core.theme.HelloTheme
import java.time.Instant
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Preview(showBackground = true, backgroundColor = 0xFF08090A)
@Composable
private fun LibraryScreenPreview() {
    HelloTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            LibraryScreen(
                state = LibraryUiState(
                    isLoading = false,
                    referenceNow = previewReferenceNow,
                    decks = listOf(previewDeck("deck-1", "Viajes"), previewDeck("deck-2", "Trabajo")),
                    cards = previewCards(),
                ),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF08090A)
@Composable
private fun LibraryScreenEmptyPreview() {
    HelloTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            LibraryScreen(state = LibraryUiState(isLoading = false))
        }
    }
}

private val previewCreatedAt: LocalDateTime = LocalDateTime.parse("2026-01-01T00:00:00")
private val previewReferenceNow: Instant = Instant.parse("2026-01-01T12:00:00Z")
private const val PREVIEW_UPCOMING_REVIEW_DAYS = 3L
private val previewUpcomingReviewAt: Long =
    previewReferenceNow.plus(PREVIEW_UPCOMING_REVIEW_DAYS, ChronoUnit.DAYS).toEpochMilli()

private fun previewDeck(id: String, name: String): Deck = Deck(
    id = id.toDeckId(),
    name = name,
    description = "",
    createdAt = previewCreatedAt,
    cards = emptyList(),
    cardsCount = 0L,
)

private fun previewCards(): List<LibraryFlashcard> = listOf(
    previewCard(
        id = "1",
        word = "compelling",
        translation = "convincente",
        deckName = "Viajes",
        status = EnrichmentStatus.ENRICHED,
        nextReviewAt = null,
    ),
    previewCard(
        id = "2",
        word = "leverage",
        translation = "aprovechar",
        deckName = "Trabajo",
        status = EnrichmentStatus.ENRICHED,
        nextReviewAt = previewReferenceNow.minus(1, ChronoUnit.DAYS).toEpochMilli(),
    ),
    previewCard(
        id = "3",
        word = "brittle",
        translation = "",
        deckName = "Trabajo",
        status = EnrichmentStatus.PENDING,
        nextReviewAt = null,
    ),
    previewCard(
        id = "4",
        word = "hoard",
        translation = "",
        deckName = "Viajes",
        status = EnrichmentStatus.FAILED,
        nextReviewAt = null,
    ),
    previewCard(
        id = "5",
        word = "thrive",
        translation = "prosperar",
        deckName = "Viajes",
        status = EnrichmentStatus.ENRICHED,
        nextReviewAt = previewUpcomingReviewAt,
    ),
)

private fun previewCard(
    id: String,
    word: String,
    translation: String,
    deckName: String,
    status: EnrichmentStatus,
    nextReviewAt: Long?,
): LibraryFlashcard = LibraryFlashcard(
    id = id.toFlashcardId(),
    deckId = "deck-1".toDeckId(),
    deckName = deckName,
    word = word,
    translation = translation,
    meaning = "",
    enrichmentStatus = status,
    enrichmentFailure = null,
    nextReviewAt = nextReviewAt,
)
