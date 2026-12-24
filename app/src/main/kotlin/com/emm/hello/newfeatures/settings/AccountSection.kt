package com.emm.hello.newfeatures.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.emm.domain.generation.GenerationCredits
import com.emm.hello.R
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
internal fun AccountSection(
    isAccountLinked: Boolean,
    accountEmail: String?,
    isLinkingAccount: Boolean,
    generationCredits: GenerationCredits?,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    SettingsSection(label = stringResource(R.string.settings_section_account)) {
        SettingsRow(
            icon = Icons.Outlined.AccountCircle,
            title = stringResource(R.string.settings_google_account_title),
            subtitle = googleAccountSubtitle(isAccountLinked, accountEmail),
            isBusy = isLinkingAccount,
            enabled = !isAccountLinked,
            onClick = { onIntent(SettingsUiIntent.LinkGoogleAccount) },
            trailing = { if (!isAccountLinked) ChevronTrailing() },
        )
        SettingsRowSeparator()
        SettingsRow(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.settings_generation_credits_title),
            subtitle = generationCreditsSubtitle(generationCredits),
            enabled = false,
            onClick = {},
            trailing = {},
        )
    }
}

@Composable
private fun googleAccountSubtitle(isAccountLinked: Boolean, accountEmail: String?): String {
    if (!isAccountLinked) return stringResource(R.string.settings_google_account_not_linked)
    return accountEmail ?: stringResource(R.string.settings_google_account_linked)
}

@Composable
private fun generationCreditsSubtitle(generationCredits: GenerationCredits?): String {
    if (generationCredits == null) {
        return stringResource(R.string.settings_generation_credits_unknown)
    }
    val renewsAt: String = LocalDateTime
        .ofInstant(generationCredits.resetAt, ZoneId.systemDefault())
        .toLocalTime()
        .toHourMinute()
    return pluralStringResource(
        R.plurals.settings_generation_credits_subtitle,
        generationCredits.remaining,
        generationCredits.remaining,
        renewsAt,
    )
}
