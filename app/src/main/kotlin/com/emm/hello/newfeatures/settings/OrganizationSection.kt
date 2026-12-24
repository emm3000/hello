package com.emm.hello.newfeatures.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.emm.hello.R

@Composable
internal fun OrganizationSection(onDecks: () -> Unit) {
    SettingsSection(label = stringResource(R.string.settings_section_organization)) {
        SettingsRow(
            icon = Icons.AutoMirrored.Outlined.List,
            title = stringResource(R.string.decks_title),
            subtitle = stringResource(R.string.settings_decks_subtitle),
            onClick = onDecks,
        )
    }
}
