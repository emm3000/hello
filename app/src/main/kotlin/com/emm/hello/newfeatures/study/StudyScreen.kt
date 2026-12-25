package com.emm.hello.newfeatures.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.domain.ids.FlashcardId
import com.emm.hello.R
import com.emm.hello.core.audio.AudioState
import com.emm.hello.core.theme.cardHues
import com.emm.hello.core.theme.pageBackground
import com.emm.hello.core.ui.HSpeakerButton
import com.emm.hello.newfeatures.shared.undoOfferStaysAbove

private const val WORD_UTTERANCE_ID: String = "study_word"

@Composable
fun StudyScreen(
    state: StudyUiState,
    audioState: AudioState,
    onIntent: (StudyUiIntent) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeech: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics: HapticFeedback = LocalHapticFeedback.current
    val cardOnScreen: FlashcardId? = state.currentItem?.flashcardId
    var cardFace: CardFace by remember(cardOnScreen) { mutableStateOf(CardFace.Front) }
    val stage: StudyStage = state.stageOn(cardFace)
    val revealedWord: String? = state.revealedWordOn(cardFace, stage)

    BackHandler(onBack = { onIntent(StudyUiIntent.ExitClicked) })
    LaunchedEffect(cardOnScreen) { onStopSpeech() }
    LaunchedEffect(revealedWord) { if (revealedWord == null) onStopSpeech() }

    StudyFrame(background = animatedBackground(state, stage), modifier = modifier) {
        StudyHeader(
            state = state,
            stage = stage,
            revealedWord = revealedWord,
            audioState = audioState,
            onExit = { onIntent(StudyUiIntent.ExitClicked) },
            onSpeak = onSpeak,
            onStopSpeech = onStopSpeech,
        )
        StudyCanvas(
            state = state,
            stage = stage,
            cardFace = cardFace,
            onTapCard = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                cardFace = cardFace.next
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        StudyActionDock(
            stage = stage,
            item = state.currentItem,
            moreNewCards = state.moreNewCards,
            onRevealAnswer = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                cardFace = CardFace.Back
            },
            onGrade = { item, grade ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onIntent(StudyUiIntent.ReviewAnswered(item = item, reviewGrade = grade))
            },
            onIntent = onIntent,
            modifier = Modifier.undoOfferStaysAbove(),
        )
    }
}

@Composable
private fun StudyFrame(
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
private fun StudyHeader(
    state: StudyUiState,
    stage: StudyStage,
    revealedWord: String?,
    audioState: AudioState,
    onExit: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeech: () -> Unit,
) {
    val cardPosition: Int? = state.cardPositionIn(stage)
    StudyTop(
        position = cardPosition?.let { stringResource(R.string.study_position, it, state.totalCount) },
        progress = cardPosition?.let { it.toFloat() / state.totalCount.toFloat() },
        onClose = onExit,
        actions = {
            if (revealedWord != null) {
                HSpeakerButton(
                    isSpeaking = audioState.isSpeaking(WORD_UTTERANCE_ID),
                    onSpeak = { onSpeak(revealedWord, WORD_UTTERANCE_ID) },
                    onStop = onStopSpeech,
                    enabled = audioState.isTtsReady,
                )
            }
        },
    )
}

@Composable
private fun animatedBackground(state: StudyUiState, stage: StudyStage): Color {
    val background: Color by animateColorAsState(
        targetValue = if (stage.hasCard) state.cardHue() else pageBackground,
        animationSpec = tween(durationMillis = CARD_TRANSITION_DURATION_MS),
        label = "study_background",
    )
    return background
}

private fun StudyUiState.cardHue(): Color {
    if (totalCount <= 0) return cardHues.first()
    val cardIndex: Int = minOf(reviewedCount, totalCount - 1)
    return cardHues[cardIndex % cardHues.size]
}

private fun StudyUiState.cardPositionIn(stage: StudyStage): Int? {
    if (!stage.hasCard || totalCount <= 0) return null
    return minOf(reviewedCount + 1, totalCount)
}

private fun StudyUiState.revealedWordOn(cardFace: CardFace, stage: StudyStage): String? {
    if (!stage.hasCard) return null
    return currentItem?.takeIf { it.revealsWordOn(cardFace) }?.word
}
