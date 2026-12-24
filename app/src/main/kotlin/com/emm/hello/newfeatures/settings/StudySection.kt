package com.emm.hello.newfeatures.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.emm.domain.study.DailyNewCardLimit
import com.emm.hello.R
import com.emm.hello.core.ui.HDropdownMenu
import com.emm.hello.core.ui.HMenuItem

@Composable
internal fun StudySection(
    dailyNewCardLimit: DailyNewCardLimit,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    var isLimitMenuExpanded: Boolean by remember { mutableStateOf(false) }
    SettingsSection(label = stringResource(R.string.settings_section_study)) {
        Box {
            SettingsRow(
                icon = Icons.Outlined.School,
                title = stringResource(R.string.settings_new_cards_per_day_title),
                subtitle = newCardsPerDayLabel(dailyNewCardLimit),
                onClick = { isLimitMenuExpanded = true },
            )
            HDropdownMenu(
                expanded = isLimitMenuExpanded,
                onDismissRequest = { isLimitMenuExpanded = false },
                items = DailyNewCardLimit.entries.map { limit ->
                    HMenuItem(
                        label = newCardsPerDayLabel(limit),
                        onClick = {
                            isLimitMenuExpanded = false
                            onIntent(SettingsUiIntent.DailyNewCardLimitSelected(limit))
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun newCardsPerDayLabel(limit: DailyNewCardLimit): String =
    pluralStringResource(R.plurals.settings_new_cards_per_day_value, limit.cards, limit.cards)
