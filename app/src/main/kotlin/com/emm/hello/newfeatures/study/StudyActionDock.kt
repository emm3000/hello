package com.emm.hello.newfeatures.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.domain.study.ReviewGrade
import com.emm.hello.R
import com.emm.hello.core.theme.bricolage
import com.emm.hello.core.theme.helloShapes
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.onInk
import com.emm.hello.core.theme.outline
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant

private val gradeButtonMinHeight: Dp = 56.dp

// The buttons still take taps while they fade out, so they keep the card they were shown for.
private data class DockContent(val stage: StudyStage, val item: StudySessionItem?)

@Composable
internal fun StudyActionDock(
    stage: StudyStage,
    item: StudySessionItem?,
    moreNewCards: Int,
    onRevealAnswer: () -> Unit,
    onGrade: (StudySessionItem?, ReviewGrade) -> Unit,
    onIntent: (StudyUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = DockContent(stage, item),
        transitionSpec = {
            fadeIn(tween(CARD_TRANSITION_DURATION_MS)) togetherWith
                fadeOut(tween(CARD_EXIT_FADE_DURATION_MS)) using
                SizeTransform(clip = false) { _, _ ->
                    spring(stiffness = Spring.StiffnessMediumLow)
                }
        },
        label = "study_action_dock",
        modifier = modifier.fillMaxWidth(),
    ) { shown ->
        when (shown.stage) {
            StudyStage.Loading -> Unit
            StudyStage.Error -> ErrorActions(onIntent = onIntent)
            StudyStage.Empty -> EmptyActions(moreNewCards = moreNewCards, onIntent = onIntent)
            StudyStage.Recall -> RecallActions(onRevealAnswer = onRevealAnswer)
            StudyStage.Grade -> GradeActions(onGrade = { grade -> onGrade(shown.item, grade) })
            StudyStage.Done -> DoneActions(moreNewCards = moreNewCards, onIntent = onIntent)
        }
    }
}

@Composable
private fun ErrorActions(onIntent: (StudyUiIntent) -> Unit) {
    HButton(
        text = stringResource(R.string.study_error_retry),
        onClick = { onIntent(StudyUiIntent.RetryLoad) },
        variant = HButtonVariant.Primary,
        full = true,
    )
}

@Composable
private fun EmptyActions(moreNewCards: Int, onIntent: (StudyUiIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (moreNewCards > 0) {
            StudyMoreButton(
                count = moreNewCards,
                onClick = { onIntent(StudyUiIntent.StudyMoreClicked) },
                variant = HButtonVariant.Primary,
            )
        }
        HButton(
            text = stringResource(R.string.study_empty_create_card_cta),
            onClick = { onIntent(StudyUiIntent.CreateCardClicked) },
            variant = HButtonVariant.Secondary,
            full = true,
        )
    }
}

@Composable
private fun RecallActions(onRevealAnswer: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HButton(
            text = stringResource(R.string.study_recall_cta_reveal),
            onClick = onRevealAnswer,
            variant = HButtonVariant.Primary,
            full = true,
        )
        Text(
            text = stringResource(R.string.study_recall_hint),
            fontFamily = schibsted,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GradeActions(onGrade: (ReviewGrade) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GradeForgotButton(
            onClick = { onGrade(ReviewGrade.AGAIN) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = gradeButtonMinHeight),
        )
        GradeKnewButton(
            onClick = { onGrade(ReviewGrade.GOOD) },
            onLongClick = { onGrade(ReviewGrade.EASY) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = gradeButtonMinHeight),
        )
    }
}

@Composable
private fun DoneActions(moreNewCards: Int, onIntent: (StudyUiIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HButton(
            text = stringResource(R.string.study_done_get_new_words),
            onClick = { onIntent(StudyUiIntent.GetNewWordsClicked) },
            variant = HButtonVariant.Primary,
            full = true,
        )
        if (moreNewCards > 0) {
            StudyMoreButton(
                count = moreNewCards,
                onClick = { onIntent(StudyUiIntent.StudyMoreClicked) },
                variant = HButtonVariant.Secondary,
            )
        }
        HButton(
            text = stringResource(R.string.study_done_add_word),
            onClick = { onIntent(StudyUiIntent.CreateCardClicked) },
            variant = HButtonVariant.Secondary,
            full = true,
        )
        HButton(
            text = stringResource(R.string.study_done_back),
            onClick = { onIntent(StudyUiIntent.ExitClicked) },
            variant = HButtonVariant.Text,
            full = true,
        )
    }
}

@Composable
private fun StudyMoreButton(
    count: Int,
    onClick: () -> Unit,
    variant: HButtonVariant,
) {
    HButton(
        text = stringResource(R.string.study_more_cta, count),
        onClick = onClick,
        variant = variant,
        full = true,
    )
}

@Composable
private fun GradeForgotButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape: RoundedCornerShape = MaterialTheme.helloShapes.control
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Transparent, shape)
            .border(1.dp, outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.study_grade_forgot),
            fontFamily = schibsted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = ink,
        )
    }
}

@Composable
private fun GradeKnewButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape: RoundedCornerShape = MaterialTheme.helloShapes.control
    val haptics: HapticFeedback = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(ink, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.study_grade_knew),
            fontFamily = bricolage,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = onInk,
        )
    }
}
