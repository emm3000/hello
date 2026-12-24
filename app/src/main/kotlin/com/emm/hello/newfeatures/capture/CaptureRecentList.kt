package com.emm.hello.newfeatures.capture

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.ids.FlashcardId
import com.emm.hello.R
import com.emm.hello.core.theme.hairline
import com.emm.hello.core.theme.helloShapes
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing

private const val NEW_CAPTURE_HIGHLIGHT_MILLIS: Int = 1500

private val noHighlight: () -> Float = { 0f }

@Composable
internal fun CaptureRecentList(
    state: CaptureUiState,
    newCaptureHighlight: () -> Float,
    onIntent: (CaptureUiIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.capture_recent_label),
            fontFamily = schibsted,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = inkSoft,
        )

        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)) {
            state.recentCaptures.forEachIndexed { index, capture ->
                val isNewest: Boolean = index == 0
                CaptureRecentRow(
                    capture = capture,
                    isOnline = state.isOnline,
                    isNewest = isNewest,
                    highlight = if (isNewest) newCaptureHighlight else noHighlight,
                    onClick = { onIntent(CaptureUiIntent.RecentCaptureClicked(capture.flashcardId)) },
                )
            }
        }
    }
}

@Composable
internal fun rememberNewCaptureHighlight(
    newestCaptureId: FlashcardId?,
    onNewCapture: () -> Unit,
): () -> Float {
    val highlight: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val currentOnNewCapture: () -> Unit by rememberUpdatedState(onNewCapture)
    var acknowledgedCaptureId: String? by rememberSaveable { mutableStateOf(newestCaptureId?.value) }

    LaunchedEffect(newestCaptureId) {
        if (newestCaptureId == null || newestCaptureId.value == acknowledgedCaptureId) return@LaunchedEffect
        acknowledgedCaptureId = newestCaptureId.value
        currentOnNewCapture()
        highlight.snapTo(1f)
        highlight.animateTo(0f, tween(durationMillis = NEW_CAPTURE_HIGHLIGHT_MILLIS))
    }

    return { highlight.value }
}

@Composable
private fun CaptureRecentRow(
    capture: RecentCapture,
    isOnline: Boolean,
    isNewest: Boolean,
    highlight: () -> Float,
    onClick: () -> Unit,
) {
    val statusLabel: String = stringResource(capture.status.labelRes(isOnline = isOnline))
    val rowDescription: String = stringResource(R.string.capture_recent_row_description, capture.word, statusLabel)

    Column(
        modifier = Modifier
            .bleedHorizontally(MaterialTheme.spacing.sm)
            .fillMaxWidth()
            .clip(MaterialTheme.helloShapes.control)
            .drawBehind { drawRect(color = hairline.copy(alpha = hairline.alpha * highlight())) }
            .clickable(onClickLabel = stringResource(R.string.capture_recent_open_card), onClick = onClick)
            .semantics {
                contentDescription = rowDescription
                if (isNewest) liveRegion = LiveRegionMode.Polite
            }
            .padding(horizontal = MaterialTheme.spacing.sm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = capture.word,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
                style = MaterialTheme.typography.titleMedium,
                color = ink,
            )
            Text(
                text = statusLabel,
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.bodySmall,
                color = inkSoft,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = inkSoft,
                modifier = Modifier.size(MaterialTheme.spacing.lg),
            )
        }

        CaptureFailureMessage(capture = capture)
    }
}

internal fun Modifier.bleedHorizontally(bleed: Dp): Modifier = layout { measurable, constraints ->
    val bleedPx: Int = bleed.roundToPx()
    val widened: Constraints = if (constraints.hasBoundedWidth) {
        constraints.copy(maxWidth = constraints.maxWidth + bleedPx * 2)
    } else {
        constraints
    }
    val placeable: Placeable = measurable.measure(widened)
    val width: Int = constraints.constrainWidth(placeable.width - bleedPx * 2)
    layout(width, placeable.height) {
        placeable.place(-bleedPx, 0)
    }
}

@Composable
private fun CaptureFailureMessage(capture: RecentCapture) {
    val reasonRes: Int = capture.failureReasonRes ?: return
    val message: String = stringResource(reasonRes)

    Text(
        text = message,
        fontFamily = schibsted,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = inkSoft,
    )
}

private fun EnrichmentStatus.labelRes(isOnline: Boolean): Int = when (this) {
    EnrichmentStatus.PENDING ->
        if (isOnline) R.string.capture_status_preparing else R.string.capture_status_waiting_for_connection
    EnrichmentStatus.ENRICHED -> R.string.capture_status_ready
    EnrichmentStatus.FAILED -> R.string.capture_status_failed
}
