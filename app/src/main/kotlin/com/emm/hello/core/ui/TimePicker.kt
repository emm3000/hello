package com.emm.hello.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.domain.reminder.StudyReminderSettings
import com.emm.hello.R
import com.emm.hello.core.theme.HelloTheme
import com.emm.hello.core.theme.helloShapes
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.theme.surface
import com.emm.hello.core.theme.surfaceRaised
import java.time.LocalTime

@Composable
fun HTimePickerDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.settings_reminder_time_title),
    confirmText: String = stringResource(R.string.save),
    cancelText: String = stringResource(R.string.cancel),
) {
    val startTime: LocalTime = remember(initialTime) { initialTime.roundedToMinuteStep() }
    var hour: Int by rememberSaveable { mutableIntStateOf(startTime.hour) }
    var minute: Int by rememberSaveable { mutableIntStateOf(startTime.minute) }

    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.helloShapes.container,
        containerColor = surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                WheelTimePicker(
                    hour = hour,
                    minute = minute,
                    onHourChange = { hour = it },
                    onMinuteChange = { minute = it },
                )
            }
        },
        confirmButton = {
            HButton(
                text = confirmText,
                onClick = { onConfirm(LocalTime.of(hour, minute)) },
                variant = HButtonVariant.Primary,
            )
        },
        dismissButton = {
            HButton(
                text = cancelText,
                onClick = onDismiss,
                variant = HButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun WheelTimePicker(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style: TextStyle = MaterialTheme.typography.headlineLarge
    val density: Density = LocalDensity.current
    val rowHeight: Dp = with(density) { style.lineHeight.toDp() } + MaterialTheme.spacing.md

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = rowHeight * ROWS_ABOVE_CENTRE)
                .clip(MaterialTheme.helloShapes.control)
                .background(surfaceRaised),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeWheel(
                range = hourWheelRange,
                initialValue = hour,
                onValueChange = onHourChange,
                label = stringResource(R.string.time_picker_hour),
                style = style,
                rowHeight = rowHeight,
            )
            Text(text = ":", style = style, color = inkMuted)
            TimeWheel(
                range = minuteWheelRange,
                initialValue = minute,
                onValueChange = onMinuteChange,
                label = stringResource(R.string.time_picker_minute),
                style = style,
                rowHeight = rowHeight,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun WheelTimePickerPreview() {
    HelloTheme {
        Surface(color = surface) {
            var hour: Int by remember { mutableIntStateOf(StudyReminderSettings.DEFAULT_TIME.hour) }
            var minute: Int by remember { mutableIntStateOf(StudyReminderSettings.DEFAULT_TIME.minute) }
            WheelTimePicker(
                hour = hour,
                minute = minute,
                onHourChange = { hour = it },
                onMinuteChange = { minute = it },
                modifier = Modifier.padding(MaterialTheme.spacing.lg),
            )
        }
    }
}
