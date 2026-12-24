package com.emm.hello.newfeatures.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkFaint
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HChip
import com.emm.hello.core.ui.HSwitch
import com.emm.hello.core.ui.HTimePickerDialog
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun DailyWordsSection(
    isEnabled: Boolean,
    time: LocalTime,
    days: Set<DayOfWeek>,
    isNotificationPermissionGranted: Boolean,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    SettingsSection(label = stringResource(R.string.settings_section_daily_words)) {
        DailyWordsSwitchRow(
            isEnabled = isEnabled,
            isNotificationPermissionGranted = isNotificationPermissionGranted,
            onIntent = onIntent,
        )
        SettingsRowSeparator()
        SettingsRow(
            icon = Icons.Outlined.Schedule,
            title = stringResource(R.string.settings_daily_words_time_title),
            subtitle = time.toHourMinute(),
            enabled = isEnabled,
            isDimmed = !isEnabled,
            onClick = { onIntent(SettingsUiIntent.EditDailyWordsTime) },
        )
        SettingsRowSeparator()
        DailyWordsDaysRow(
            days = days,
            enabled = isEnabled,
            onToggleDay = { onIntent(SettingsUiIntent.ToggleDailyWordsDay(it)) },
        )
    }
}

@Composable
private fun DailyWordsSwitchRow(
    isEnabled: Boolean,
    isNotificationPermissionGranted: Boolean,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    val rowIntent: SettingsUiIntent = if (isNotificationPermissionGranted) {
        SettingsUiIntent.SetDailyWordsEnabled(!isEnabled)
    } else {
        SettingsUiIntent.OpenNotificationSettings
    }
    SettingsRow(
        icon = Icons.Outlined.Translate,
        title = stringResource(R.string.settings_daily_words_title),
        subtitle = dailyWordsSubtitle(isNotificationPermissionGranted),
        subtitleTone = if (isNotificationPermissionGranted) SubtitleTone.Muted else SubtitleTone.Danger,
        onClick = { onIntent(rowIntent) },
        trailing = {
            HSwitch(
                checked = isEnabled,
                onCheckedChange = { onIntent(SettingsUiIntent.SetDailyWordsEnabled(it)) },
            )
        },
    )
}

@Composable
private fun dailyWordsSubtitle(isNotificationPermissionGranted: Boolean): String =
    if (isNotificationPermissionGranted) {
        stringResource(R.string.settings_daily_words_subtitle)
    } else {
        stringResource(R.string.settings_notifications_blocked)
    }

@Composable
private fun DailyWordsDaysRow(
    days: Set<DayOfWeek>,
    enabled: Boolean,
    onToggleDay: (DayOfWeek) -> Unit,
) {
    val contentColor: Color = if (enabled) ink else inkFaint
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.spacing.lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.settings_daily_words_days_title),
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
            )
            WeekdayChips(days = days, enabled = enabled, onToggleDay = onToggleDay)
        }
    }
}

@Composable
private fun WeekdayChips(
    days: Set<DayOfWeek>,
    enabled: Boolean,
    onToggleDay: (DayOfWeek) -> Unit,
) {
    val locale: Locale = LocalConfiguration.current.locales[0]
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
    ) {
        DayOfWeek.entries.forEach { day: DayOfWeek ->
            HChip(
                label = day.getDisplayName(TextStyle.SHORT, locale),
                active = day in days,
                enabled = enabled,
                onClick = { onToggleDay(day) },
            )
        }
    }
}

@Composable
internal fun DailyWordsTimePicker(dailyWordsTime: LocalTime, onIntent: (SettingsUiIntent) -> Unit) {
    HTimePickerDialog(
        initialTime = dailyWordsTime,
        onConfirm = { onIntent(SettingsUiIntent.SetDailyWordsTime(it)) },
        onDismiss = { onIntent(SettingsUiIntent.DismissDailyWordsTimePicker) },
        title = stringResource(R.string.settings_daily_words_time_picker_title),
    )
}
