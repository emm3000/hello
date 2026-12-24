package com.emm.hello.newfeatures.settings

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.inkMuted

@Composable
internal fun AboutSection(buildInfo: BuildInfo, onIntent: (SettingsUiIntent) -> Unit) {
    SettingsSection(label = stringResource(R.string.settings_section_about)) {
        SettingsRow(
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.settings_build_title),
            subtitle = buildInfo.label,
            onClick = { onIntent(SettingsUiIntent.CopyBuildInfo) },
            trailing = { CopyTrailing() },
        )
    }
}

@Composable
private fun CopyTrailing() {
    Icon(
        imageVector = Icons.Outlined.ContentCopy,
        contentDescription = null,
        tint = inkMuted,
        modifier = Modifier.size(18.dp),
    )
}
