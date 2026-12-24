package com.emm.hello.newfeatures.settings

import com.emm.data.export.IncompatibleSchemaException
import com.emm.domain.account.Account
import com.emm.domain.account.AccountLinkResult
import com.emm.hello.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SettingsOutcomeMessagesTest {

    @Test
    fun `a backup from another schema version is reported as incompatible`() {
        val error = IncompatibleSchemaException(actualVersion = 9)

        assertThat(importErrorMessage(error)).isEqualTo(R.string.settings_backup_incompatible)
    }

    @Test
    fun `an incompatible schema buried in the causes is still reported as incompatible`() {
        val error = Exception("outer", Exception("middle", IncompatibleSchemaException(actualVersion = 9)))

        assertThat(importErrorMessage(error)).isEqualTo(R.string.settings_backup_incompatible)
    }

    @Test
    fun `signing in to an existing account without an email falls back to the linked message`() {
        val result = AccountLinkResult.SwitchedToExisting(ACCOUNT_WITHOUT_EMAIL)

        assertThat(linkSuccessEffect(result))
            .isEqualTo(SettingsUiEffect.ShowSuccess(R.string.settings_google_link_success))
    }

    private companion object {
        val ACCOUNT_WITHOUT_EMAIL: Account = Account(id = "existing", email = null, isAnonymous = false)
    }
}
