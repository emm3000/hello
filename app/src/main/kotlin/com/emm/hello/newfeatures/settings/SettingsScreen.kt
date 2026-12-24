package com.emm.hello.newfeatures.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.inkFaint
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.metadata
import com.emm.hello.core.theme.pageBackground
import com.emm.hello.core.theme.spacing
import com.emm.hello.core.ui.HTopBar
import com.emm.hello.newfeatures.shared.undoOfferStaysAbove

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (SettingsUiIntent) -> Unit,
    onNavigateBack: () -> Unit,
    onDecks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsFrame(
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    ) {
        itemWithSpaceBelow(32.dp) { SettingsHeader() }
        settingsSections(state = state, onIntent = onIntent, onDecks = onDecks)
        item { SettingsFooter() }
    }

    if (state.isConfirmDialogVisible) {
        RestoreBackupDialog(onIntent = onIntent)
    }
    if (state.isReminderTimePickerVisible) {
        ReminderTimePicker(reminderTime = state.reminderTime, onIntent = onIntent)
    }
    if (state.isDailyWordsTimePickerVisible) {
        DailyWordsTimePicker(dailyWordsTime = state.dailyWordsTime, onIntent = onIntent)
    }
}

@Composable
private fun SettingsFrame(
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = pageBackground,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                HTopBar(onBack = onNavigateBack)
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = MaterialTheme.spacing.screenGutter,
                        end = MaterialTheme.spacing.screenGutter,
                        top = MaterialTheme.spacing.sm,
                        bottom = 40.dp,
                    ),
                    content = content,
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .undoOfferStaysAbove(),
            )
        }
    }
}

private fun LazyListScope.settingsSections(
    state: SettingsUiState,
    onIntent: (SettingsUiIntent) -> Unit,
    onDecks: () -> Unit,
) {
    itemWithSpaceBelow(28.dp) { OrganizationSection(onDecks = onDecks) }
    itemWithSpaceBelow(28.dp) { StudySection(dailyNewCardLimit = state.dailyNewCardLimit, onIntent = onIntent) }
    itemWithSpaceBelow(28.dp) {
        RemindersSection(
            isReminderEnabled = state.isReminderEnabled,
            reminderTime = state.reminderTime,
            isNotificationPermissionGranted = state.isNotificationPermissionGranted,
            onIntent = onIntent,
        )
    }
    itemWithSpaceBelow(28.dp) {
        DailyWordsSection(
            isEnabled = state.isDailyWordsEnabled,
            time = state.dailyWordsTime,
            days = state.dailyWordsDays,
            isNotificationPermissionGranted = state.isNotificationPermissionGranted,
            onIntent = onIntent,
        )
    }
    itemWithSpaceBelow(28.dp) {
        AccountSection(
            isAccountLinked = state.isAccountLinked,
            accountEmail = state.account?.email,
            isLinkingAccount = state.isLinkingAccount,
            generationCredits = state.generationCredits,
            onIntent = onIntent,
        )
    }
    itemWithSpaceBelow(28.dp) {
        DataSection(isExporting = state.isExporting, isImporting = state.isImporting, onIntent = onIntent)
    }
    itemWithSpaceBelow(40.dp) { AboutSection(buildInfo = state.buildInfo, onIntent = onIntent) }
}

private fun LazyListScope.itemWithSpaceBelow(space: Dp, content: @Composable () -> Unit) {
    item {
        content()
        Spacer(Modifier.height(space))
    }
}

@Composable
private fun SettingsHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_eyebrow).uppercase(),
            style = MaterialTheme.typography.metadata,
            color = inkMuted,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.settings_headline),
            style = MaterialTheme.typography.displayMedium,
            color = ink,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.titleMedium,
            color = inkMuted,
        )
    }
}

@Composable
private fun SettingsFooter() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_footer_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = inkMuted,
        )
        Text(
            text = stringResource(R.string.settings_footer_meta),
            style = MaterialTheme.typography.metadata,
            color = inkFaint,
        )
    }
}
