package com.emm.hello.newfeatures.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.domain.study.NextDueBatch
import com.emm.hello.R
import com.emm.hello.core.theme.cardHues
import com.emm.hello.core.theme.helloShapes
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.spacing

private const val STACK_ASPECT_RATIO: Float = 300f / 220f
private const val STACK_BACK_ROTATION: Float = -5f
private const val STACK_MIDDLE_ROTATION: Float = 4f
private val stackBackOffset: Dp = 10.dp
private val stackMiddleOffset: Dp = 6.dp
private val stackMaxWidth: Dp = 300.dp

@Composable
internal fun TodayCardStack(state: TodayUiState, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .widthIn(max = stackMaxWidth)
            .fillMaxWidth()
            .aspectRatio(STACK_ASPECT_RATIO),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = stackBackOffset)
                .graphicsLayer { rotationZ = STACK_BACK_ROTATION }
                .clip(MaterialTheme.helloShapes.container)
                .background(cardHues[2]),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = stackMiddleOffset)
                .graphicsLayer { rotationZ = STACK_MIDDLE_ROTATION }
                .clip(MaterialTheme.helloShapes.container)
                .background(cardHues[1]),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(MaterialTheme.helloShapes.container)
                .background(cardHues[0]),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column(
                modifier = Modifier.padding(MaterialTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
            ) {
                StackCopy(state = state)
            }
        }
    }
}

@Composable
private fun StackCopy(state: TodayUiState) {
    when {
        state.isLoading -> Unit
        state.hasSessionReady -> {
            Text(
                text = pluralStringResource(
                    R.plurals.today_word_count,
                    state.cardsDueToday,
                    state.cardsDueToday,
                ),
                style = MaterialTheme.typography.displaySmall,
                color = ink,
            )
            Text(
                text = stringResource(R.string.today_estimate, state.estimatedSessionMinutes),
                style = MaterialTheme.typography.bodyMedium,
                color = inkMuted,
            )
        }
        else -> {
            Text(
                text = stringResource(R.string.today_nothing_due),
                style = MaterialTheme.typography.displaySmall,
                color = ink,
            )
            Text(
                text = nothingDueCopy(state),
                style = MaterialTheme.typography.bodyMedium,
                color = inkMuted,
            )
        }
    }
}

@Composable
private fun nothingDueCopy(state: TodayUiState): String {
    if (state.moreNewCards <= 0) return nextDueCopy(state.nextDue)

    return pluralStringResource(
        R.plurals.today_new_waiting,
        state.moreNewCards,
        state.moreNewCards,
    )
}

@Composable
private fun nextDueCopy(nextDue: NextDueBatch?): String {
    if (nextDue == null) return stringResource(R.string.today_next_due_none)

    val words: String = pluralStringResource(
        R.plurals.today_word_count,
        nextDue.cardCount,
        nextDue.cardCount,
    )
    return when (nextDue.daysFromToday) {
        0 -> stringResource(R.string.today_next_due_later_today, words)
        1 -> stringResource(R.string.today_next_due_tomorrow, words)
        else -> pluralStringResource(
            R.plurals.today_next_due_in_days,
            nextDue.daysFromToday,
            words,
            nextDue.daysFromToday,
        )
    }
}
