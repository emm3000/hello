package com.emm.hello.newfeatures.settings

import androidx.annotation.StringRes
import com.emm.data.export.IncompatibleSchemaException
import com.emm.domain.account.AccountLinkResult
import com.emm.hello.R

internal fun linkSuccessEffect(result: AccountLinkResult): SettingsUiEffect.ShowSuccess = when (result) {
    is AccountLinkResult.Linked -> SettingsUiEffect.ShowSuccess(R.string.settings_google_link_success)
    is AccountLinkResult.SwitchedToExisting -> signedInEffect(result.account.email)
}

private fun signedInEffect(email: String?): SettingsUiEffect.ShowSuccess {
    if (email == null) return SettingsUiEffect.ShowSuccess(R.string.settings_google_link_success)
    return SettingsUiEffect.ShowSuccess(R.string.settings_google_signed_in_as, email)
}

@StringRes
internal fun importErrorMessage(error: Throwable): Int = when {
    error is IncompatibleSchemaException || hasCause<IncompatibleSchemaException>(error) ->
        R.string.settings_backup_incompatible
    else -> R.string.settings_backup_restore_failed
}

private inline fun <reified T : Throwable> hasCause(error: Throwable): Boolean {
    var current: Throwable? = error.cause
    while (current != null && current !== error) {
        if (current is T) return true
        current = current.cause
    }
    return false
}
