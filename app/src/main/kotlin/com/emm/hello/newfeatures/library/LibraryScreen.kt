package com.emm.hello.newfeatures.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.domain.deck.Deck
import com.emm.domain.ids.DeckId
import com.emm.domain.library.LibraryFlashcard
import com.emm.hello.R
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.core.ui.HChip
import com.emm.hello.core.ui.HEmptyState
import com.emm.hello.core.ui.HLoadingSpinner
import com.emm.hello.core.ui.HSearchBar
import com.emm.hello.core.ui.HSeparator
import com.emm.hello.core.ui.HTopBar
import java.time.Instant

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    state: LibraryUiState = LibraryUiState(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onIntent: (LibraryUiIntent) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            HTopBar(
                onBack = onBack,
                title = stringResource(R.string.library_title),
                actions = { CardCounter(count = state.cards.size) },
            )

            SearchAndDeckFilter(state = state, onIntent = onIntent)
            LibraryContent(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = MaterialTheme.spacing.xl),
        )
    }
}

@Composable
private fun CardCounter(count: Int) {
    Text(
        text = pluralStringResource(R.plurals.library_card_counter, count, count),
        fontFamily = schibsted,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = inkMuted,
        modifier = Modifier.padding(end = 18.dp),
    )
}

@Composable
private fun SearchAndDeckFilter(state: LibraryUiState, onIntent: (LibraryUiIntent) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = MaterialTheme.spacing.screenGutter)) {
        Spacer(Modifier.height(6.dp))
        HSearchBar(
            value = state.query,
            onValueChange = { value -> onIntent(LibraryUiIntent.QueryChanged(value)) },
            placeholder = stringResource(R.string.library_search_placeholder),
            clearContentDescription = stringResource(R.string.library_search_clear_content_description),
            leadingIconContentDescription = stringResource(R.string.library_search_icon_content_description),
        )

        if (state.decks.size > 1) {
            Spacer(Modifier.height(MaterialTheme.spacing.md))
            DeckFilterRow(
                decks = state.decks,
                selectedDeckId = state.selectedDeckId,
                onDeckToggled = { deckId -> onIntent(LibraryUiIntent.DeckFilterToggled(deckId)) },
                onClear = { onIntent(LibraryUiIntent.FiltersCleared) },
            )
        }
        Spacer(Modifier.height(MaterialTheme.spacing.lg))
    }
}

@Composable
private fun DeckFilterRow(
    decks: List<Deck>,
    selectedDeckId: DeckId?,
    onDeckToggled: (DeckId) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allActive: Boolean = selectedDeckId == null
        HChip(
            label = stringResource(R.string.library_chip_all),
            active = allActive,
            onClick = { if (!allActive) onClear() },
        )
        decks.forEach { deck ->
            HChip(
                label = deck.name,
                active = selectedDeckId == deck.id,
                onClick = { onDeckToggled(deck.id) },
            )
        }
    }
}

@Composable
private fun LibraryContent(
    state: LibraryUiState,
    onIntent: (LibraryUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> LoadingContent(modifier = modifier)

        state.isLibraryEmpty -> EmptyLibrary(
            onAddWord = { onIntent(LibraryUiIntent.CaptureRequested) },
            modifier = modifier,
        )

        state.hasNoResults -> NoSearchResults(
            onClearFilters = { onIntent(LibraryUiIntent.FiltersCleared) },
            modifier = modifier,
        )

        else -> CardList(
            modifier = modifier,
            cards = state.cards,
            referenceNow = state.referenceNow,
            onCardClick = { card -> onIntent(LibraryUiIntent.CardOpened(card)) },
        )
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        HLoadingSpinner(size = 28.dp, color = inkMuted, strokeWidth = 2.dp)
    }
}

@Composable
private fun EmptyLibrary(onAddWord: () -> Unit, modifier: Modifier = Modifier) {
    HEmptyState(
        modifier = modifier,
        headline = stringResource(R.string.library_empty_headline),
        accentWord = stringResource(R.string.library_empty_accent_word),
        body = stringResource(R.string.library_empty_body),
        primaryCta = {
            HButton(
                text = stringResource(R.string.library_empty_cta),
                onClick = onAddWord,
                variant = HButtonVariant.Primary,
            )
        },
    )
}

@Composable
private fun NoSearchResults(onClearFilters: () -> Unit, modifier: Modifier = Modifier) {
    HEmptyState(
        modifier = modifier,
        headline = stringResource(R.string.library_no_results_headline),
        body = stringResource(R.string.library_no_results_body),
        ghostCta = {
            HButton(
                text = stringResource(R.string.library_no_results_cta),
                onClick = onClearFilters,
                variant = HButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun CardList(
    cards: List<LibraryFlashcard>,
    referenceNow: Instant,
    onCardClick: (LibraryFlashcard) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(cards, key = { it.id.value }) { card ->
            LibraryRow(
                card = card,
                referenceNow = referenceNow,
                onClick = { onCardClick(card) },
            )
            HSeparator(modifier = Modifier.padding(horizontal = MaterialTheme.spacing.screenGutter))
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
