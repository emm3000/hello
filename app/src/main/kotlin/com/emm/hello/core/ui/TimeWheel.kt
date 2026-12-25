package com.emm.hello.core.ui

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkFaint
import com.emm.hello.core.theme.spacing
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val VISIBLE_ROWS: Int = 5
internal const val ROWS_ABOVE_CENTRE: Int = VISIBLE_ROWS / 2
private const val EDGE_ROW_ALPHA: Float = 0.5f
private const val OFF_CENTRE_SCALE: Float = 0.9f

@Composable
internal fun TimeWheel(
    range: WheelRange,
    initialValue: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    style: TextStyle,
    rowHeight: Dp,
) {
    val density: Density = LocalDensity.current
    val rowHeightPx: Float = with(density) { rowHeight.toPx() }
    val listState: LazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = range.startIndexFor(initialValue),
    )
    val centredIndex: State<Int> = remember(listState, rowHeightPx) {
        derivedStateOf { listState.centredIndex(rowHeightPx) }
    }
    val scope: CoroutineScope = rememberCoroutineScope()

    TickAndReportCentredValue(range = range, centredIndex = centredIndex, onValueChange = onValueChange)

    LazyColumn(
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
        contentPadding = PaddingValues(vertical = rowHeight * ROWS_ABOVE_CENTRE),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(rememberWheelWidth(range, style) + MaterialTheme.spacing.xl * 2)
            .height(rowHeight * VISIBLE_ROWS)
            .adjustableWheelSemantics(
                label = label,
                range = range,
                centredValue = range.valueAt(centredIndex.value),
                onValueRequested = { value ->
                    val index: Int = range.nearestIndexFor(value, centredIndex.value)
                    scope.launch { listState.animateScrollToItem(index) }
                },
            ),
    ) {
        items(count = range.virtualCount) { index ->
            WheelRow(
                value = range.valueAt(index),
                style = style,
                height = rowHeight,
                distanceFromCentre = { listState.rowDistanceFromCentre(index, rowHeightPx) },
            )
        }
    }
}

@Composable
private fun TickAndReportCentredValue(
    range: WheelRange,
    centredIndex: State<Int>,
    onValueChange: (Int) -> Unit,
) {
    val haptics: HapticFeedback = LocalHapticFeedback.current
    val currentOnValueChange: (Int) -> Unit by rememberUpdatedState(onValueChange)

    LaunchedEffect(centredIndex, range) {
        snapshotFlow { range.valueAt(centredIndex.value) }
            .distinctUntilChanged()
            .drop(1)
            .collect { value ->
                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                currentOnValueChange(value)
            }
    }
}

private fun Modifier.adjustableWheelSemantics(
    label: String,
    range: WheelRange,
    centredValue: Int,
    onValueRequested: (Int) -> Unit,
): Modifier = clearAndSetSemantics {
    contentDescription = label
    stateDescription = centredValue.toString()
    progressBarRangeInfo = ProgressBarRangeInfo(
        current = centredValue.toFloat(),
        range = 0f..range.maxValue.toFloat(),
        steps = range.rowCount - 2,
    )
    setProgress { target ->
        onValueRequested(target.roundToInt())
        true
    }
}

@Composable
private fun WheelRow(
    value: Int,
    style: TextStyle,
    height: Dp,
    distanceFromCentre: () -> Float,
) {
    Box(
        modifier = Modifier
            .height(height)
            .graphicsLayer {
                val distance: Float = distanceFromCentre()
                alpha = rowAlpha(distance)
                val scale: Float = lerp(1f, OFF_CENTRE_SCALE, distance.coerceIn(0f, 1f))
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value.toTwoDigits(),
            style = style,
            color = ink,
        )
    }
}

@Composable
private fun rememberWheelWidth(range: WheelRange, style: TextStyle): Dp {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val density: Density = LocalDensity.current
    return remember(range, style, density) {
        val widestPx: Int = (0 until range.rowCount).maxOf { row ->
            measurer.measure(range.valueAt(row).toTwoDigits(), style).size.width
        }
        with(density) { widestPx.toDp() }
    }
}

private fun LazyListState.centredIndex(rowHeightPx: Float): Int =
    if (firstVisibleItemScrollOffset > rowHeightPx / 2) firstVisibleItemIndex + 1 else firstVisibleItemIndex

private fun LazyListState.rowDistanceFromCentre(index: Int, rowHeightPx: Float): Float {
    val scrolledRows: Float = firstVisibleItemIndex + firstVisibleItemScrollOffset / rowHeightPx
    return abs(index - scrolledRows)
}

private fun rowAlpha(distance: Float): Float {
    val nearFade: Float = lerp(1f, inkFaint.alpha, distance.coerceIn(0f, 1f))
    val farFade: Float = lerp(1f, EDGE_ROW_ALPHA, (distance - 1f).coerceIn(0f, 1f))
    return nearFade * farFade
}

private fun Int.toTwoDigits(): String = toString().padStart(2, '0')
