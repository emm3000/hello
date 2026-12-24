package com.emm.hello.newfeatures.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.hello.R
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant

@Composable
internal fun TodayActions(
    state: TodayUiState,
    onStudy: () -> Unit,
    onStudyMore: () -> Unit,
    onCapture: () -> Unit,
    onLibrary: () -> Unit,
    onGetNewWords: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        when {
            state.isLoading -> Unit
            state.hasSessionReady -> SessionReadyActions(
                onStudy = onStudy,
                onCapture = onCapture,
                onLibrary = onLibrary,
            )
            else -> NothingDueActions(
                moreNewCards = state.moreNewCards,
                onStudyMore = onStudyMore,
                onGetNewWords = onGetNewWords,
                onCapture = onCapture,
                onLibrary = onLibrary,
            )
        }
    }
}

@Composable
private fun SessionReadyActions(
    onStudy: () -> Unit,
    onCapture: () -> Unit,
    onLibrary: () -> Unit,
) {
    HButton(
        text = stringResource(R.string.today_start),
        onClick = onStudy,
        variant = HButtonVariant.Primary,
        full = true,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        HButton(
            text = stringResource(R.string.today_add_word),
            onClick = onCapture,
            variant = HButtonVariant.Secondary,
            icon = Icons.Default.Add,
            modifier = Modifier.weight(1f),
        )
        HButton(
            text = stringResource(R.string.today_library),
            onClick = onLibrary,
            variant = HButtonVariant.Secondary,
            icon = Icons.AutoMirrored.Filled.List,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NothingDueActions(
    moreNewCards: Int,
    onStudyMore: () -> Unit,
    onGetNewWords: () -> Unit,
    onCapture: () -> Unit,
    onLibrary: () -> Unit,
) {
    val hasMoreNewCards: Boolean = moreNewCards > 0
    if (hasMoreNewCards) {
        HButton(
            text = stringResource(R.string.study_more_cta, moreNewCards),
            onClick = onStudyMore,
            variant = HButtonVariant.Primary,
            full = true,
        )
    }
    HButton(
        text = stringResource(R.string.today_get_new_words),
        onClick = onGetNewWords,
        variant = if (hasMoreNewCards) HButtonVariant.Secondary else HButtonVariant.Primary,
        full = true,
        icon = Icons.Default.AutoAwesome,
    )
    HButton(
        text = stringResource(R.string.today_add_word),
        onClick = onCapture,
        variant = HButtonVariant.Secondary,
        full = true,
        icon = Icons.Default.Add,
    )
    HButton(
        text = stringResource(R.string.today_library),
        onClick = onLibrary,
        variant = HButtonVariant.Text,
        full = true,
        icon = Icons.AutoMirrored.Filled.List,
    )
}
