package com.emm.hello.newfeatures.capture

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.domain.deck.Deck
import com.emm.hello.R
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HDropdownMenu
import com.emm.hello.core.ui.HMenuItem

@Composable
internal fun CaptureDeckPicker(
    state: CaptureUiState,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    val targetDeck: Deck = state.targetDeck ?: return
    if (state.decks.size <= 1) return

    Box {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(
                    onClickLabel = stringResource(R.string.capture_deck_picker_content_description),
                    onClick = { onIntent(CaptureUiIntent.DeckPickerOpened) },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.capture_deck_label),
                fontFamily = schibsted,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                color = inkSoft,
            )

            Text(
                text = targetDeck.name,
                fontFamily = schibsted,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = ink,
            )

            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = inkSoft,
                modifier = Modifier.size(MaterialTheme.spacing.lg),
            )
        }

        HDropdownMenu(
            expanded = state.isDeckPickerOpen,
            onDismissRequest = { onIntent(CaptureUiIntent.DeckPickerDismissed) },
            items = state.decks.map { candidate ->
                HMenuItem(
                    label = candidate.name,
                    onClick = { onIntent(CaptureUiIntent.DeckSelected(candidate.id)) },
                    icon = if (candidate.id == targetDeck.id) Icons.Outlined.Check else null,
                )
            },
        )
    }
}
