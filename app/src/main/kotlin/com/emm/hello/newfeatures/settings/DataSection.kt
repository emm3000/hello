package com.emm.hello.newfeatures.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.emm.hello.R
import com.emm.hello.core.ui.HAlertDialog

@Composable
internal fun DataSection(
    isExporting: Boolean,
    isImporting: Boolean,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    SettingsSection(label = stringResource(R.string.settings_section_data)) {
        SettingsRow(
            icon = Icons.Outlined.Download,
            title = stringResource(R.string.export_data),
            subtitle = stringResource(R.string.settings_export_subtitle),
            isBusy = isExporting,
            onClick = { onIntent(SettingsUiIntent.ExportData) },
        )
        SettingsRowSeparator()
        SettingsRow(
            icon = Icons.Outlined.Upload,
            title = stringResource(R.string.restore_backup),
            subtitle = stringResource(R.string.settings_import_subtitle),
            subtitleTone = SubtitleTone.Danger,
            isBusy = isImporting,
            onClick = { onIntent(SettingsUiIntent.ImportData) },
        )
    }
}

@Composable
internal fun RestoreBackupDialog(onIntent: (SettingsUiIntent) -> Unit) {
    HAlertDialog(
        onDismiss = { onIntent(SettingsUiIntent.CancelImport) },
        onConfirm = { onIntent(SettingsUiIntent.ConfirmImport) },
        title = stringResource(R.string.restore_confirm_title),
        description = stringResource(R.string.restore_confirm_description),
        confirmText = stringResource(R.string.restore_confirm_yes),
        cancelText = stringResource(R.string.restore_confirm_no),
        icon = Icons.Outlined.Delete,
        isDangerous = true,
    )
}
