package com.emm.hello.newfeatures.suggest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.hello.R
import com.emm.hello.core.theme.bricolage
import com.emm.hello.core.theme.cardPeriwinkle
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.core.ui.HChip
import com.emm.hello.core.ui.HEmptyState
import com.emm.hello.core.ui.HLoadingSpinner
import com.emm.hello.core.ui.HTopBar
import com.emm.hello.newfeatures.shared.creditsAvailableAfterMessage
import com.emm.hello.newfeatures.shared.undoOfferStaysAbove

@Composable
fun SuggestScreen(
    state: SuggestUiState,
    onIntent: (SuggestUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = cardPeriwinkle) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            HTopBar(onBack = { onIntent(SuggestUiIntent.BackClicked) })

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = MaterialTheme.spacing.screenGutter)
                    .padding(bottom = 24.dp),
            ) {
                when {
                    state.isLoading -> SuggestLoadingState(modifier = Modifier.weight(1f))
                    state.loadFailure != null -> SuggestFailureState(
                        failure = state.loadFailure,
                        onIntent = onIntent,
                        modifier = Modifier.weight(1f),
                    )
                    state.words.isEmpty() -> SuggestEmptyState(onIntent = onIntent, modifier = Modifier.weight(1f))
                    else -> SuggestLoadedContent(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SuggestLoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HLoadingSpinner(color = ink)
            Text(
                text = stringResource(R.string.suggest_loading),
                fontFamily = schibsted,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = inkMuted,
            )
        }
    }
}

@Composable
private fun SuggestFailureState(
    failure: SuggestLoadFailure,
    onIntent: (SuggestUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (failure) {
        SuggestLoadFailure.Offline -> SuggestOfflineState(onIntent = onIntent, modifier = modifier)
        is SuggestLoadFailure.CreditsExhausted -> SuggestErrorState(
            body = failure.message(),
            onIntent = onIntent,
            modifier = modifier,
        )
        SuggestLoadFailure.Technical -> SuggestErrorState(
            body = stringResource(R.string.suggest_error_body),
            onIntent = onIntent,
            modifier = modifier,
        )
    }
}

@Composable
private fun SuggestLoadFailure.CreditsExhausted.message(): String {
    if (resetAt == null) return stringResource(R.string.suggest_daily_cap_none)
    return creditsAvailableAfterMessage(resetAt)
}

@Composable
private fun SuggestErrorState(
    body: String,
    onIntent: (SuggestUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    HEmptyState(
        modifier = modifier.fillMaxSize(),
        headline = stringResource(R.string.suggest_error_title),
        body = body,
        primaryCta = {
            HButton(
                text = stringResource(R.string.suggest_retry),
                onClick = { onIntent(SuggestUiIntent.Retry) },
                modifier = Modifier.undoOfferStaysAbove(),
                variant = HButtonVariant.Primary,
                full = true,
            )
        },
        ghostCta = {
            HButton(
                text = stringResource(R.string.suggest_not_now),
                onClick = { onIntent(SuggestUiIntent.BackClicked) },
                modifier = Modifier.undoOfferStaysAbove(),
                variant = HButtonVariant.Text,
                full = true,
            )
        },
    )
}

@Composable
private fun SuggestOfflineState(onIntent: (SuggestUiIntent) -> Unit, modifier: Modifier = Modifier) {
    HEmptyState(
        modifier = modifier.fillMaxSize(),
        headline = stringResource(R.string.suggest_offline_title),
        body = stringResource(R.string.suggest_offline_body),
        primaryCta = {
            HButton(
                text = stringResource(R.string.suggest_retry),
                onClick = { onIntent(SuggestUiIntent.Retry) },
                modifier = Modifier.undoOfferStaysAbove(),
                variant = HButtonVariant.Primary,
                full = true,
            )
        },
        ghostCta = {
            HButton(
                text = stringResource(R.string.suggest_not_now),
                onClick = { onIntent(SuggestUiIntent.BackClicked) },
                modifier = Modifier.undoOfferStaysAbove(),
                variant = HButtonVariant.Text,
                full = true,
            )
        },
    )
}

@Composable
private fun SuggestEmptyState(onIntent: (SuggestUiIntent) -> Unit, modifier: Modifier = Modifier) {
    HEmptyState(
        modifier = modifier.fillMaxSize(),
        headline = stringResource(R.string.suggest_empty_title),
        body = stringResource(R.string.suggest_empty_body),
        primaryCta = {
            HButton(
                text = stringResource(R.string.suggest_retry),
                onClick = { onIntent(SuggestUiIntent.Retry) },
                modifier = Modifier.undoOfferStaysAbove(),
                variant = HButtonVariant.Primary,
                full = true,
            )
        },
    )
}

@Composable
private fun SuggestLoadedContent(
    state: SuggestUiState,
    onIntent: (SuggestUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.suggest_eyebrow).uppercase(),
                fontFamily = schibsted,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = 0.08.em,
                color = inkMuted,
            )
            Text(
                text = state.situation,
                fontFamily = bricolage,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                color = ink,
            )
            val creditsRemaining: Int? = state.creditsRemaining
            if (state.isCreditsNoticeVisible && creditsRemaining != null) {
                SuggestCreditsNotice(creditsRemaining = creditsRemaining)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.words.forEach { word ->
                    HChip(
                        label = "${word.word} · ${word.translation}",
                        active = word.word in state.selectedWords,
                        onClick = { onIntent(SuggestUiIntent.WordToggled(word.word)) },
                    )
                }
            }
        }

        SuggestDock(state = state, onIntent = onIntent)
    }
}

@Composable
private fun SuggestCreditsNotice(creditsRemaining: Int) {
    Text(
        text = pluralStringResource(R.plurals.suggest_credits_remaining, creditsRemaining, creditsRemaining),
        style = MaterialTheme.typography.bodySmall,
        color = inkMuted,
    )
}

@Composable
private fun SuggestDock(state: SuggestUiState, onIntent: (SuggestUiIntent) -> Unit) {
    Column(
        modifier = Modifier.undoOfferStaysAbove(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val addLabel: String = if (state.selectedCount > 0) {
            pluralStringResource(R.plurals.suggest_add_selected, state.selectedCount, state.selectedCount)
        } else {
            stringResource(R.string.suggest_pick_some)
        }
        HButton(
            text = addLabel,
            onClick = { onIntent(SuggestUiIntent.AddSelected) },
            enabled = state.canAdd,
            variant = HButtonVariant.Primary,
            full = true,
        )
        HButton(
            text = stringResource(R.string.suggest_not_now),
            onClick = { onIntent(SuggestUiIntent.BackClicked) },
            variant = HButtonVariant.Text,
            full = true,
        )
    }
}
