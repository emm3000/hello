package com.emm.hello.newfeatures.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.hello.R
import com.emm.hello.core.theme.destructiveInk
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HButton
import com.emm.hello.core.ui.HButtonVariant
import com.emm.hello.newfeatures.capture.messageRes
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val creditsResetFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun EnrichmentNotice(
    status: EnrichmentStatus,
    failedEnrichment: FailedEnrichment?,
    onIntent: (FlashcardDetailUiIntent) -> Unit,
) {
    when (status) {
        EnrichmentStatus.ENRICHED -> Unit
        EnrichmentStatus.PENDING -> Text(
            text = stringResource(R.string.library_status_pending),
            fontFamily = schibsted,
            fontSize = 13.sp,
            color = inkMuted,
        )
        EnrichmentStatus.FAILED -> Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
            Text(
                text = stringResource(R.string.library_status_failed),
                fontFamily = schibsted,
                fontSize = 13.sp,
                color = destructiveInk,
            )
            if (failedEnrichment != null) {
                FailedEnrichmentNotice(failedEnrichment = failedEnrichment, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun FailedEnrichmentNotice(
    failedEnrichment: FailedEnrichment,
    onIntent: (FlashcardDetailUiIntent) -> Unit,
) {
    Text(
        text = failedEnrichment.message(),
        style = MaterialTheme.typography.bodySmall,
        color = inkMuted,
    )

    when (failedEnrichment.action) {
        FailedEnrichmentAction.TryAgain -> HButton(
            text = stringResource(R.string.card_detail_try_again),
            onClick = { onIntent(FlashcardDetailUiIntent.TryAgainClicked) },
            variant = HButtonVariant.Primary,
            full = true,
        )
        FailedEnrichmentAction.WriteItMyself -> HButton(
            text = stringResource(R.string.card_detail_write_it_myself),
            onClick = { onIntent(FlashcardDetailUiIntent.EditFlashcard) },
            variant = HButtonVariant.Primary,
            full = true,
        )
        FailedEnrichmentAction.None -> Unit
    }
}

@Composable
private fun FailedEnrichment.message(): String = when (cause) {
    EnrichmentFailureCause.Technical -> stringResource(R.string.card_detail_failure_technical)
    EnrichmentFailureCause.AppCheckRejected -> stringResource(R.string.card_detail_failure_app_check_rejected)
    is EnrichmentFailureCause.WordProblem -> stringResource(cause.problem.messageRes())
    EnrichmentFailureCause.CreditsExhausted -> creditsMessage()
}

@Composable
private fun FailedEnrichment.creditsMessage(): String {
    val resetAt: Instant = creditsResetAt ?: return stringResource(R.string.card_detail_failure_credits_available)
    if (canRetry) return stringResource(R.string.card_detail_failure_credits_available)
    val availableAt: String = LocalDateTime
        .ofInstant(resetAt, ZoneId.systemDefault())
        .toLocalTime()
        .format(creditsResetFormatter)
    return stringResource(R.string.card_detail_failure_credits_until, availableAt)
}
