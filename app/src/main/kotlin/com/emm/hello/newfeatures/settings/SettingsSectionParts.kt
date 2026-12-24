package com.emm.hello.newfeatures.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.emm.hello.core.theme.destructiveInk
import com.emm.hello.core.theme.helloShapes
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkFaint
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.theme.surface
import com.emm.hello.core.ui.HLoadingSpinner
import com.emm.hello.core.ui.HSectionLabel
import com.emm.hello.core.ui.HSeparator
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val hourMinuteFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

internal fun LocalTime.toHourMinute(): String = format(hourMinuteFormatter)

@Composable
internal fun SettingsSection(
    label: String,
    rows: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HSectionLabel(label = label)
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = surface,
            shape = MaterialTheme.helloShapes.control,
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = rows)
        }
    }
}

internal enum class SubtitleTone { Muted, Danger }

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    subtitleTone: SubtitleTone = SubtitleTone.Muted,
    isBusy: Boolean = false,
    enabled: Boolean = true,
    isDimmed: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = { ChevronTrailing() },
) {
    val titleColor: Color = if (isDimmed) inkFaint else ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled && !isBusy) { onClick() }
            .padding(horizontal = MaterialTheme.spacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = titleColor,
            modifier = Modifier.size(22.dp),
        )
        SettingsRowText(
            title = title,
            titleColor = titleColor,
            subtitle = subtitle,
            subtitleColor = if (isDimmed) inkFaint else subtitleTone.color(),
            modifier = Modifier.weight(1f),
        )
        if (isBusy) {
            HLoadingSpinner(size = 18.dp, color = ink, strokeWidth = 2.dp)
        } else {
            trailing()
        }
    }
}

@Composable
private fun SettingsRowText(
    title: String,
    titleColor: Color,
    subtitle: String,
    subtitleColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = titleColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = subtitleColor,
        )
    }
}

@Composable
private fun SubtitleTone.color(): Color = when (this) {
    SubtitleTone.Muted -> inkMuted
    SubtitleTone.Danger -> destructiveInk
}

@Composable
internal fun ChevronTrailing() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = inkMuted,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
internal fun SettingsRowSeparator() {
    HSeparator(modifier = Modifier.padding(horizontal = MaterialTheme.spacing.lg))
}
