package com.emm.hello.newfeatures.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.Flashcard
import com.emm.hello.R
import com.emm.hello.core.audio.AudioState
import com.emm.hello.core.theme.bricolage
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.inkSoft
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.ui.HSpeakerButton
import com.emm.hello.core.ui.underlineFirstMatch

private const val WORD_UTTERANCE_ID = "card_word"
private const val EXAMPLE_UTTERANCE_ID = "card_example"

@Composable
internal fun CardBody(
    flashcard: Flashcard,
    failedEnrichment: FailedEnrichment?,
    onIntent: (FlashcardDetailUiIntent) -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopSpeech: () -> Unit,
    audioState: AudioState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        WordBlock(
            flashcard = flashcard,
            onSpeak = onSpeak,
            onStopSpeech = onStopSpeech,
            audioState = audioState,
        )

        if (flashcard.translation.isNotBlank()) {
            Text(
                text = flashcard.translation,
                fontFamily = bricolage,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.02).em,
                color = ink,
            )
        }

        ExampleBlock(
            example = flashcard.examples.firstOrNull(),
            word = flashcard.word,
            onSpeak = onSpeak,
            onStopSpeech = onStopSpeech,
            audioState = audioState,
        )

        ReferenceLine(flashcard = flashcard)

        CapturedInputLine(flashcard = flashcard)

        EnrichmentNotice(
            status = flashcard.enrichmentStatus,
            failedEnrichment = failedEnrichment,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun WordBlock(
    flashcard: Flashcard,
    onSpeak: (String, String) -> Unit,
    onStopSpeech: () -> Unit,
    audioState: AudioState,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = flashcard.word,
                fontFamily = bricolage,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 40.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.02).em,
                color = ink,
            )

            if (flashcard.phonetic.isNotBlank()) {
                Text(
                    text = flashcard.phonetic,
                    fontFamily = schibsted,
                    fontSize = 15.sp,
                    color = inkMuted,
                )
            }
        }

        HSpeakerButton(
            isSpeaking = audioState.isSpeaking(WORD_UTTERANCE_ID),
            onSpeak = { onSpeak(flashcard.word, WORD_UTTERANCE_ID) },
            onStop = onStopSpeech,
            enabled = audioState.isTtsReady && flashcard.word.isNotBlank(),
        )
    }
}

@Composable
private fun ExampleBlock(
    example: Example?,
    word: String,
    onSpeak: (String, String) -> Unit,
    onStopSpeech: () -> Unit,
    audioState: AudioState,
) {
    if (example == null || example.text.isBlank()) return

    val isSpeakingExample: Boolean = audioState.isSpeaking(EXAMPLE_UTTERANCE_ID)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = underlineFirstMatch(example.text, word),
                modifier = Modifier.weight(1f),
                fontFamily = schibsted,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                lineHeight = 28.sp,
                color = ink,
            )

            HSpeakerButton(
                isSpeaking = isSpeakingExample,
                onSpeak = { onSpeak(example.text, EXAMPLE_UTTERANCE_ID) },
                onStop = onStopSpeech,
                contentDescription = stringResource(
                    if (isSpeakingExample) {
                        R.string.stop_example_speech_desc
                    } else {
                        R.string.speak_example_desc
                    },
                ),
                tint = inkSoft,
                iconSize = 20.dp,
                buttonSize = 40.dp,
                enabled = audioState.isTtsReady,
            )
        }

        if (example.translation.isNotBlank()) {
            Text(
                text = example.translation,
                fontFamily = schibsted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = inkSoft,
            )
        }
    }
}

@Composable
private fun ReferenceLine(flashcard: Flashcard) {
    val reference: String = listOf(flashcard.partOfSpeech, flashcard.meaning)
        .filter(String::isNotBlank)
        .joinToString(" · ")

    if (reference.isBlank()) return

    Text(
        text = reference,
        fontFamily = schibsted,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        color = inkMuted,
    )
}

@Composable
private fun CapturedInputLine(flashcard: Flashcard) {
    val capturedInput: String = flashcard.capturedInput

    if (capturedInput.isBlank() || capturedInput.equals(flashcard.word, ignoreCase = true)) return

    Text(
        text = stringResource(R.string.card_detail_captured_input, capturedInput),
        fontFamily = schibsted,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        color = inkMuted,
    )
}
