package com.emm.hello.newfeatures.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.emm.hello.R
import com.emm.hello.core.ui.HSwitch
import com.emm.hello.core.ui.HTimePickerDialog
import java.time.LocalTime

@Composable
internal fun RemindersSection(
    isReminderEnabled: Boolean,
    reminderTime: LocalTime,
    isNotificationPermissionGranted: Boolean,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    val rowIntent: SettingsUiIntent = if (isNotificationPermissionGranted) {
        SettingsUiIntent.EditReminderTime
    } else {
        SettingsUiIntent.OpenNotificationSettings
    }
    SettingsSection(label = stringResource(R.string.settings_section_reminders)) {
        SettingsRow(
            icon = Icons.Outlined.Notifications,
            title = stringResource(R.string.settings_study_reminder_title),
            subtitle = reminderSubtitle(isNotificationPermissionGranted, reminderTime),
            subtitleTone = if (isNotificationPermissionGranted) SubtitleTone.Muted else SubtitleTone.Danger,
            onClick = { onIntent(rowIntent) },
            trailing = {
                HSwitch(
                    checked = isReminderEnabled,
                    onCheckedChange = { onIntent(SettingsUiIntent.SetReminderEnabled(it)) },
                )
            },
        )
    }
}

@Composable
private fun reminderSubtitle(isNotificationPermissionGranted: Boolean, reminderTime: LocalTime): String =
    if (isNotificationPermissionGranted) {
        stringResource(R.string.settings_study_reminder_subtitle, reminderTime.toHourMinute())
    } else {
        stringResource(R.string.settings_notifications_blocked)
    }

@Composable
internal fun ReminderTimePicker(reminderTime: LocalTime, onIntent: (SettingsUiIntent) -> Unit) {
    HTimePickerDialog(
        initialTime = reminderTime,
        onConfirm = { onIntent(SettingsUiIntent.SetReminderTime(it)) },
        onDismiss = { onIntent(SettingsUiIntent.DismissReminderTimePicker) },
        title = stringResource(R.string.settings_reminder_time_title),
    )
}
