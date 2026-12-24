package com.emm.hello.newfeatures.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt

class UndoOfferObstacles {

    private val areas: SnapshotStateMap<Any, Rect> = mutableStateMapOf()

    fun report(owner: Any, area: Rect) {
        areas[owner] = area
    }

    fun forget(owner: Any) {
        areas.remove(owner)
    }

    fun offerBottom(restingBottom: Int, offerHeight: Int): Int =
        areas.values
            .filterNot { area -> area.isEmpty }
            .sortedByDescending { area -> area.bottom }
            .fold(restingBottom) { bottom, area ->
                if (area.bottom > bottom - offerHeight) minOf(bottom, area.top.roundToInt()) else bottom
            }
            .coerceAtLeast(offerHeight)
}

internal val localUndoOfferObstacles: ProvidableCompositionLocal<UndoOfferObstacles> =
    staticCompositionLocalOf { UndoOfferObstacles() }

@Composable
fun Modifier.undoOfferStaysAbove(): Modifier {
    val obstacles: UndoOfferObstacles = localUndoOfferObstacles.current
    val owner: Any = remember { Any() }

    DisposableEffect(obstacles, owner) {
        onDispose { obstacles.forget(owner) }
    }

    return onGloballyPositioned { coordinates -> obstacles.report(owner, coordinates.boundsInRoot()) }
}

internal fun Modifier.placeUndoOfferAbove(obstacles: UndoOfferObstacles): Modifier = layout { measurable, constraints ->
    val offer: Placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val bottom: Int = obstacles.offerBottom(restingBottom = constraints.maxHeight, offerHeight = offer.height)
        offer.place(x = (constraints.maxWidth - offer.width) / 2, y = bottom - offer.height)
    }
}
