package com.emm.hello.newfeatures.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.ui.underlineFirstMatch

internal const val CARD_TRANSITION_DURATION_MS: Int = 220
internal const val CARD_EXIT_FADE_DURATION_MS: Int = 160
private const val CARD_ENTER_SCALE: Float = 0.96f
private const val CARD_EXIT_SCALE: Float = 0.92f

private val StudySessionItem.isProduction: Boolean
    get() = direction == StudyDirection.PRODUCTION

@Composable
internal fun StudyCard(
    item: StudySessionItem,
    cardFace: CardFace,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = item,
        transitionSpec = { nextCardTransition() },
        label = "card_transition",
        modifier = modifier.fillMaxSize(),
    ) { shownItem ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onTap,
                ),
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedContent(
                targetState = cardFace,
                transitionSpec = {
                    fadeIn(tween(CARD_TRANSITION_DURATION_MS)) togetherWith fadeOut(tween(CARD_EXIT_FADE_DURATION_MS))
                },
                label = "card_face",
            ) { shownFace ->
                when (shownFace) {
                    CardFace.Front -> FlashcardFront(item = shownItem)
                    CardFace.Back -> FlashcardBack(item = shownItem)
                }
            }
        }
    }
}

private fun nextCardTransition(): ContentTransform {
    val enterSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = CARD_TRANSITION_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
    val exitSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = CARD_EXIT_FADE_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
    return (fadeIn(enterSpec) + scaleIn(initialScale = CARD_ENTER_SCALE, animationSpec = enterSpec))
        .togetherWith(fadeOut(exitSpec) + scaleOut(targetScale = CARD_EXIT_SCALE, animationSpec = exitSpec))
}

@Composable
private fun FlashcardFront(item: StudySessionItem) {
    val promptLabelRes: Int = if (item.isProduction) {
        R.string.study_prompt_production
    } else {
        R.string.study_prompt_label
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(promptLabelRes).uppercase(),
            fontFamily = schibsted,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            letterSpacing = 0.12.em,
            color = inkMuted,
        )
        Text(
            text = if (item.isProduction) item.cue else item.word,
            fontFamily = bricolage,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 52.sp,
            lineHeight = 54.sp,
            letterSpacing = (-0.02).em,
            color = ink,
        )
        if (!item.isProduction && item.phonetic.isNotBlank()) {
            Text(
                text = item.phonetic,
                fontFamily = schibsted,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = inkMuted,
            )
        }
    }
}

@Composable
private fun FlashcardBack(item: StudySessionItem) {
    val referenceLine: String = item.referenceLine()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = if (item.isProduction) item.cue else item.word,
            fontFamily = schibsted,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            color = inkMuted,
        )
        BackAnswer(item = item)
        if (item.example.isNotBlank()) {
            BackExample(item = item)
        }
        if (referenceLine.isNotBlank()) {
            BackReferenceText(text = referenceLine)
        }
    }
}

@Composable
private fun BackAnswer(item: StudySessionItem) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (item.isProduction) item.word else item.cue,
            fontFamily = bricolage,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 46.sp,
            letterSpacing = (-0.02).em,
            color = ink,
        )
        if (item.isProduction && item.phonetic.isNotBlank()) {
            BackReferenceText(text = item.phonetic)
        }
    }
}

@Composable
private fun BackExample(item: StudySessionItem) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = underlineFirstMatch(item.example, item.word),
            fontFamily = schibsted,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            color = ink,
        )
        if (item.exampleTranslation.isNotBlank()) {
            Text(
                text = item.exampleTranslation,
                fontFamily = schibsted,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = inkSoft,
            )
        }
    }
}

@Composable
private fun BackReferenceText(text: String) {
    Text(
        text = text,
        fontFamily = schibsted,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        color = inkMuted,
    )
}

private fun StudySessionItem.referenceLine(): String {
    val referencePhonetic: String = if (isProduction) "" else phonetic
    return listOf(partOfSpeech, referencePhonetic, meaning)
        .filter(String::isNotBlank)
        .joinToString(" · ")
}
