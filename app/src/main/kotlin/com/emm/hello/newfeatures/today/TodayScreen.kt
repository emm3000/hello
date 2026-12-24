package com.emm.hello.newfeatures.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.metadata
import com.emm.hello.core.theme.pageBackground
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HIconButton
import com.emm.hello.core.ui.HRing
import com.emm.hello.newfeatures.shared.undoOfferStaysAbove
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    state: TodayUiState = TodayUiState(),
    onCapture: () -> Unit = {},
    onStudy: () -> Unit = {},
    onStudyMore: () -> Unit = {},
    onSettings: () -> Unit = {},
    onLibrary: () -> Unit = {},
    onGetNewWords: () -> Unit = {},
    onVisible: () -> Unit = {},
) {
    LaunchedEffect(Unit) {
        onVisible()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBackground)
            .systemBarsPadding()
            .padding(horizontal = MaterialTheme.spacing.screenGutter)
            .padding(bottom = MaterialTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lg),
    ) {
        TodayHeader(state = state, onSettings = onSettings)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            TodayCardStack(state = state)
        }
        TodayActions(
            state = state,
            onStudy = onStudy,
            onStudyMore = onStudyMore,
            onCapture = onCapture,
            onLibrary = onLibrary,
            onGetNewWords = onGetNewWords,
            modifier = Modifier.undoOfferStaysAbove(),
        )
    }
}

@Composable
private fun TodayHeader(
    state: TodayUiState,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.today_label).uppercase(),
            style = MaterialTheme.typography.metadata,
            color = inkMuted,
            modifier = Modifier.weight(1f),
        )
        HIconButton(
            icon = Icons.Default.Settings,
            contentDescription = stringResource(R.string.settings_content_description),
            onClick = onSettings,
            tint = inkMuted,
            iconSize = 20.dp,
            buttonSize = 44.dp,
        )
        if (!state.isLoading) {
            Spacer(modifier = Modifier.width(MaterialTheme.spacing.sm))
            val ringDescription: String = stringResource(
                R.string.today_ring_content_description,
                (state.ringProgress * 100).roundToInt(),
            )
            HRing(
                progress = state.ringProgress,
                modifier = Modifier.semantics { contentDescription = ringDescription },
            )
            Spacer(modifier = Modifier.width(MaterialTheme.spacing.sm))
            Text(
                text = stringResource(R.string.today_day_number, state.dayNumber),
                style = MaterialTheme.typography.titleSmall,
                color = ink,
            )
        }
    }
}
