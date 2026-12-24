package com.emm.hello.newfeatures.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.domain.flashcard.EnrichmentStatus
import com.emm.domain.library.LibraryFlashcard
import com.emm.hello.R
import com.emm.hello.core.theme.destructiveInk
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.schibsted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.theme.warningInk
import java.time.Instant
import java.time.ZoneId

@Composable
internal fun LibraryRow(
    card: LibraryFlashcard,
    referenceNow: Instant,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = MaterialTheme.spacing.screenGutter, vertical = MaterialTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.word,
                fontFamily = schibsted,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = ink,
            )
            if (card.translation.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = card.translation,
                    fontFamily = schibsted,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    color = inkMuted,
                    lineHeight = 19.sp,
                )
            }
        }

        RowMarker(card = card, referenceNow = referenceNow)
    }
}

@Composable
private fun RowMarker(card: LibraryFlashcard, referenceNow: Instant) {
    val marker: Pair<String, Color> = when (card.enrichmentStatus) {
        EnrichmentStatus.PENDING -> stringResource(R.string.library_status_pending) to warningInk
        EnrichmentStatus.FAILED -> stringResource(R.string.library_status_failed) to destructiveInk
        EnrichmentStatus.ENRICHED -> scheduleLabel(card = card, referenceNow = referenceNow) to inkMuted
    }

    Text(
        text = marker.first,
        fontFamily = schibsted,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = marker.second,
    )
}

@Composable
private fun scheduleLabel(card: LibraryFlashcard, referenceNow: Instant): String =
    when (val status: ScheduleStatus = card.scheduleStatus(referenceNow, ZoneId.systemDefault())) {
        ScheduleStatus.New -> stringResource(R.string.library_schedule_new)
        ScheduleStatus.DueToday -> stringResource(R.string.library_schedule_due_today)
        is ScheduleStatus.InDays -> pluralStringResource(
            R.plurals.library_schedule_in_days,
            status.days.toInt(),
            status.days.toInt(),
        )
    }
