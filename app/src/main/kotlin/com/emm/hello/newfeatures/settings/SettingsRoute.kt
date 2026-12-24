package com.emm.hello.newfeatures.settings

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.emm.hello.R
import com.emm.hello.navigation.Navigator
import com.emm.hello.newfeatures.deck.DecksRoute
import com.emm.hello.notifications.requestPostNotificationsPermission
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

private const val BACKUP_MIME_TYPE: String = "application/json"

private val isCopyAnnouncedBySystem: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

@Serializable
object SettingsRoute : NavKey

@Composable
fun SettingsDestination(navigator: Navigator) {
    val vm: SettingsViewModel = koinViewModel()
    val uiState: SettingsUiState by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.onIntent(SettingsUiIntent.RefreshNotificationPermission)
    }
    SettingsEffects(
        effects = vm.effect,
        snackbarHostState = snackbarHostState,
        onIntent = vm::onIntent,
    )
    SettingsScreen(
        state = uiState,
        snackbarHostState = snackbarHostState,
        onIntent = vm::onIntent,
        onNavigateBack = { navigator.goBack() },
        onDecks = { navigator.navigateTo(DecksRoute) },
    )
}

@Composable
private fun SettingsEffects(
    effects: Flow<SettingsUiEffect>,
    snackbarHostState: SnackbarHostState,
    onIntent: (SettingsUiIntent) -> Unit,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val context: Context = LocalContext.current
    val clipboard: Clipboard = LocalClipboard.current
    val resources: Resources = LocalResources.current
    val openExportPicker: () -> Unit = rememberExportPicker(onIntent)
    val openImportPicker: () -> Unit = rememberImportPicker(onIntent)
    val requestNotificationPermission: () -> Unit = rememberNotificationPermissionRequest(onIntent)
    val showSnackbar: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(Unit) {
        effects.collect { effect ->
            when (effect) {
                is SettingsUiEffect.ShowSuccess -> showSnackbar(resources.successMessage(effect))
                is SettingsUiEffect.ShowError -> showSnackbar(resources.getString(effect.messageRes))
                SettingsUiEffect.LaunchExportPicker -> openExportPicker()
                SettingsUiEffect.LaunchImportPicker -> openImportPicker()
                SettingsUiEffect.RequestNotificationPermission -> requestNotificationPermission()
                SettingsUiEffect.OpenNotificationSettings -> context.openNotificationSettings()
                is SettingsUiEffect.CopyToClipboard -> {
                    clipboard.copyText(label = resources.getString(R.string.settings_build_title), text = effect.text)
                    if (!isCopyAnnouncedBySystem) showSnackbar(resources.getString(R.string.settings_build_copied))
                }
            }
        }
    }
}

@Composable
private fun rememberExportPicker(onIntent: (SettingsUiIntent) -> Unit): () -> Unit {
    val launcher: ManagedActivityResultLauncher<String, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri: Uri? ->
        if (uri != null) onIntent(SettingsUiIntent.ExportUriReceived(uri))
    }
    return { launcher.launch("hello-backup-${System.currentTimeMillis()}.json") }
}

@Composable
private fun rememberImportPicker(onIntent: (SettingsUiIntent) -> Unit): () -> Unit {
    val launcher: ManagedActivityResultLauncher<Array<String>, Uri?> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) onIntent(SettingsUiIntent.ImportUriReceived(uri))
    }
    return { launcher.launch(arrayOf(BACKUP_MIME_TYPE)) }
}

@Composable
private fun rememberNotificationPermissionRequest(onIntent: (SettingsUiIntent) -> Unit): () -> Unit {
    val onSettled: () -> Unit = { onIntent(SettingsUiIntent.NotificationPermissionSettled) }
    val launcher: ManagedActivityResultLauncher<String, Boolean> = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onSettled() }
    return { launcher.requestPostNotificationsPermission(onUnavailable = onSettled) }
}

private fun Resources.successMessage(effect: SettingsUiEffect.ShowSuccess): String {
    val argument: String = effect.formatArg ?: return getString(effect.messageRes)
    return getString(effect.messageRes, argument)
}

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}

private suspend fun Clipboard.copyText(label: String, text: String) {
    setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
}
