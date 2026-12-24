package com.emm.hello.newfeatures.capture

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.emm.domain.deck.Deck
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.generation.EnrichmentFailure
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.domain.generation.InputProblem
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.hello.core.theme.HelloTheme
import java.time.LocalDateTime

@PreviewLightDark
@Composable
private fun CaptureScreenPreview() {
    HelloTheme {
        CaptureScreen(
            state = CaptureUiState(
                word = "compelling",
                targetDeck = previewStarterDeck,
                decks = listOf(previewStarterDeck, previewInterviewDeck),
                recentCaptures = listOf(
                    RecentCapture(
                        flashcardId = "1".toFlashcardId(),
                        deckId = previewStarterDeck.id,
                        word = "borrow",
                        status = EnrichmentStatus.ENRICHED,
                    ),
                    RecentCapture(
                        flashcardId = "2".toFlashcardId(),
                        deckId = previewStarterDeck.id,
                        word = "compelling",
                        status = EnrichmentStatus.PENDING,
                    ),
                    RecentCapture(
                        flashcardId = "3".toFlashcardId(),
                        deckId = previewStarterDeck.id,
                        word = "asdkjqwe",
                        status = EnrichmentStatus.FAILED,
                        failure = EnrichmentFailure(
                            EnrichmentFailureCause.WordProblem(InputProblem.Unintelligible),
                            null,
                        ),
                    ),
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onIntent = {},
        )
    }
}

private val previewStarterDeck: Deck = Deck(
    id = "deck-1".toDeckId(),
    name = "Primeras palabras",
    description = "",
    createdAt = LocalDateTime.of(2026, 1, 1, 0, 0),
    cards = emptyList(),
    cardsCount = 0L,
)

private val previewInterviewDeck: Deck = Deck(
    id = "deck-2".toDeckId(),
    name = "Job interview",
    description = "",
    createdAt = LocalDateTime.of(2026, 6, 1, 0, 0),
    cards = emptyList(),
    cardsCount = 0L,
)
