package com.emm.hello.newfeatures.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.hello.R
import com.emm.hello.core.theme.bricolage
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.ui.HEmptyState
import com.emm.hello.core.ui.HLoadingSpinner
import com.emm.hello.core.ui.HRing

@Composable
internal fun StudyCanvas(
    state: StudyUiState,
    stage: StudyStage,
    cardFace: CardFace,
    onTapCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        when (stage) {
            StudyStage.Loading -> StudyLoadingState()
            StudyStage.Error -> StudyErrorState()
            StudyStage.Empty -> StudyEmptyState(moreNewCards = state.moreNewCards)
            StudyStage.Recall,
            StudyStage.Grade -> state.currentItem?.let { item ->
                StudyCard(item = item, cardFace = cardFace, onTap = onTapCard)
            }
            StudyStage.Done -> StudyDoneState(
                reviewedCount = state.reviewedCount,
                knewCount = state.knewCount,
                forgotCount = state.forgotCount,
            )
        }
    }
}

@Composable
private fun StudyLoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        HLoadingSpinner(color = ink)
    }
}

@Composable
private fun StudyErrorState() {
    HEmptyState(
        modifier = Modifier.fillMaxSize(),
        headline = stringResource(R.string.study_error_headline),
        body = stringResource(R.string.study_error_body),
    )
}

@Composable
private fun StudyEmptyState(moreNewCards: Int) {
    val bodyRes: Int = if (moreNewCards > 0) {
        R.string.study_empty_body_more
    } else {
        R.string.study_empty_body
    }
    HEmptyState(
        modifier = Modifier.fillMaxSize(),
        headline = stringResource(R.string.study_empty_headline),
        body = stringResource(bodyRes),
    )
}

@Composable
private fun StudyDoneState(
    reviewedCount: Int,
    knewCount: Int,
    forgotCount: Int,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Box(contentAlignment = Alignment.Center) {
            HRing(progress = 1f, size = 96.dp, strokeWidth = 4.dp)
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(44.dp),
            )
        }
        Text(
            text = stringResource(R.string.study_done_title),
            fontFamily = bricolage,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 40.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.02).em,
            color = ink,
        )
        Text(
            text = stringResource(R.string.study_done_stats, reviewedCount, knewCount, forgotCount),
            fontFamily = schibsted,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = inkMuted,
        )
    }
}
