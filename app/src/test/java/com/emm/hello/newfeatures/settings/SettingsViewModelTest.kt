package com.emm.hello.newfeatures.settings

import android.net.Uri
import com.emm.data.export.BackupExporter
import com.emm.data.export.BackupImporter
import com.emm.domain.account.Account
import com.emm.domain.account.AccountLinkResult
import com.emm.domain.account.AccountRepository
import com.emm.domain.account.GetAccountUseCase
import com.emm.domain.account.LinkGoogleAccountUseCase
import com.emm.domain.dailywords.DailyWordsScheduler
import com.emm.domain.dailywords.DailyWordsSettings
import com.emm.domain.dailywords.DailyWordsSettingsRepository
import com.emm.domain.dailywords.GetDailyWordsSettingsUseCase
import com.emm.domain.dailywords.SetDailyWordsEnabledUseCase
import com.emm.domain.dailywords.SetDailyWordsTimeUseCase
import com.emm.domain.dailywords.SyncDailyWordsUseCase
import com.emm.domain.dailywords.ToggleDailyWordsDayUseCase
import com.emm.domain.generation.GenerationCredits
import com.emm.domain.generation.GenerationCreditsRepository
import com.emm.domain.reminder.GetStudyReminderSettingsUseCase
import com.emm.domain.reminder.SetStudyReminderEnabledUseCase
import com.emm.domain.reminder.SetStudyReminderTimeUseCase
import com.emm.domain.reminder.StudyReminderScheduler
import com.emm.domain.reminder.StudyReminderSettings
import com.emm.domain.reminder.StudyReminderSettingsRepository
import com.emm.domain.reminder.SyncStudyReminderUseCase
import com.emm.domain.study.DailyNewCardLimit
import com.emm.domain.study.DailyNewCardLimitRepository
import com.emm.domain.time.Clock
import com.emm.hello.MainDispatcherRule
import com.emm.hello.R
import com.emm.hello.analytics.FakeProductAnalytics
import com.emm.hello.analytics.ProductEvent
import com.emm.hello.core.auth.GoogleSignInLauncher
import com.emm.hello.core.auth.GoogleSignInResult
import com.emm.hello.notifications.NotificationPermission
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val GOOGLE_SERVER_CLIENT_ID = "server-client-id"
private val testBuildInfo = BuildInfo(versionName = "1.0.0", versionCode = 142, commit = "abc1234")
private val testNow: Instant = Instant.parse("2026-09-10T17:42:00Z")

@Suppress("LargeClass")
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val reminderRepository = FakeStudyReminderSettingsRepository(
        StudyReminderSettings(isEnabled = false, time = StudyReminderSettings.DEFAULT_TIME),
    )
    private val reminderScheduler = RecordingStudyReminderScheduler()
    private val getStudyReminderSettings = GetStudyReminderSettingsUseCase(reminderRepository)
    private val setStudyReminderEnabled = SetStudyReminderEnabledUseCase(
        reminderRepository,
        SyncStudyReminderUseCase(reminderRepository, reminderScheduler),
    )
    private val setStudyReminderTime = SetStudyReminderTimeUseCase(
        reminderRepository,
        SyncStudyReminderUseCase(reminderRepository, reminderScheduler),
    )

    private val dailyWordsRepository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT)
    private val dailyWordsScheduler = RecordingDailyWordsScheduler()

    @Before
    fun setup() {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)
    }

    private fun buildViewModel(
        exportDataSource: BackupExporter = FakeBackupExporter(),
        importDataSource: BackupImporter = FakeBackupImporter(),
        notificationPermission: NotificationPermission = FakeNotificationPermission(),
        accountRepository: AccountRepository = FakeAccountRepository(),
        googleSignInLauncher: GoogleSignInLauncher = FakeGoogleSignInLauncher(),
        generationCredits: GenerationCreditsRepository = FakeGenerationCreditsRepository(),
        clock: Clock = Clock { testNow },
        buildInfo: BuildInfo = testBuildInfo,
        dailyNewCardLimit: DailyNewCardLimitRepository = FakeDailyNewCardLimitRepository(DailyNewCardLimit.TEN),
        productAnalytics: FakeProductAnalytics = FakeProductAnalytics(),
        dailyWordsRepository: DailyWordsSettingsRepository = this.dailyWordsRepository,
        dailyWordsScheduler: DailyWordsScheduler = this.dailyWordsScheduler,
    ): SettingsViewModel {
        val syncDailyWords = SyncDailyWordsUseCase(dailyWordsRepository, dailyWordsScheduler)
        return SettingsViewModel(
            exportDataSource = exportDataSource,
            importDataSource = importDataSource,
            getStudyReminderSettings = getStudyReminderSettings,
            setStudyReminderEnabled = setStudyReminderEnabled,
            setStudyReminderTime = setStudyReminderTime,
            getDailyWordsSettings = GetDailyWordsSettingsUseCase(dailyWordsRepository),
            setDailyWordsEnabledUseCase = SetDailyWordsEnabledUseCase(dailyWordsRepository, syncDailyWords),
            setDailyWordsTimeUseCase = SetDailyWordsTimeUseCase(dailyWordsRepository, syncDailyWords),
            toggleDailyWordsDayUseCase = ToggleDailyWordsDayUseCase(dailyWordsRepository, syncDailyWords),
            dailyNewCardLimit = dailyNewCardLimit,
            notificationPermission = notificationPermission,
            getAccount = GetAccountUseCase(accountRepository),
            linkGoogleAccountUseCase = LinkGoogleAccountUseCase(accountRepository),
            googleSignInLauncher = googleSignInLauncher,
            googleServerClientId = GOOGLE_SERVER_CLIENT_ID,
            generationCredits = generationCredits,
            clock = clock,
            buildInfo = buildInfo,
            productAnalytics = productAnalytics,
        )
    }

    @Test
    fun `ExportUriReceived success emits ShowSuccess effect`() = runTest {
        val exportDataSource = FakeBackupExporter(Result.success(Unit))
        val importDataSource = FakeBackupImporter()
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/export.json")

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ExportUriReceived(uri))

        val effect = effectDeferred.await()
        assertThat(effect).isEqualTo(SettingsUiEffect.ShowSuccess(R.string.settings_backup_exported))
        assertThat(viewModel.state.value.isExporting).isFalse()
    }

    @Test
    fun `ExportUriReceived failure emits ShowError effect`() = runTest {
        val exportDataSource = FakeBackupExporter(Result.failure(Exception("Export failed")))
        val importDataSource = FakeBackupImporter()
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/export.json")

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ExportUriReceived(uri))

        val effect = effectDeferred.await()
        assertThat(effect).isInstanceOf(SettingsUiEffect.ShowError::class.java)
        assertThat((effect as SettingsUiEffect.ShowError).messageRes)
            .isEqualTo(R.string.settings_backup_export_failed)
        assertThat(viewModel.state.value.isExporting).isFalse()
    }

    @Test
    fun `ImportUriReceived shows confirmation dialog and stores uri`() = runTest {
        val exportDataSource = FakeBackupExporter()
        val importDataSource = FakeBackupImporter()
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/import.json")
        viewModel.onIntent(SettingsUiIntent.ImportUriReceived(uri))

        assertThat(viewModel.state.value.isConfirmDialogVisible).isTrue()
        assertThat(viewModel.state.value.pendingImportUri).isEqualTo(uri)
    }

    @Test
    fun `confirmImport success emits ShowSuccess and clears dialog`() = runTest {
        val exportDataSource = FakeBackupExporter()
        val importDataSource = FakeBackupImporter(Result.success(Unit))
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/import.json")
        viewModel.onIntent(SettingsUiIntent.ImportUriReceived(uri))
        assertThat(viewModel.state.value.isConfirmDialogVisible).isTrue()

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ConfirmImport)

        val effect = effectDeferred.await()
        assertThat(effect).isEqualTo(SettingsUiEffect.ShowSuccess(R.string.settings_backup_restored))
        assertThat(viewModel.state.value.isConfirmDialogVisible).isFalse()
        assertThat(viewModel.state.value.isImporting).isFalse()
        assertThat(viewModel.state.value.pendingImportUri).isNull()
    }

    @Test
    fun `confirmImport failure emits ShowError and clears dialog`() = runTest {
        val exportDataSource = FakeBackupExporter()
        val importDataSource = FakeBackupImporter(Result.failure(Exception("Import failed")))
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/import.json")
        viewModel.onIntent(SettingsUiIntent.ImportUriReceived(uri))

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ConfirmImport)

        val effect = effectDeferred.await()
        assertThat(effect).isInstanceOf(SettingsUiEffect.ShowError::class.java)
        assertThat((effect as SettingsUiEffect.ShowError).messageRes)
            .isEqualTo(R.string.settings_backup_restore_failed)
        assertThat(viewModel.state.value.isConfirmDialogVisible).isFalse()
    }

    @Test
    fun `cancelImport dismisses dialog without importing`() = runTest {
        val exportDataSource = FakeBackupExporter()
        val importDataSource = FakeBackupImporter()
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/import.json")
        viewModel.onIntent(SettingsUiIntent.ImportUriReceived(uri))
        assertThat(viewModel.state.value.isConfirmDialogVisible).isTrue()

        viewModel.onIntent(SettingsUiIntent.CancelImport)

        assertThat(viewModel.state.value.isConfirmDialogVisible).isFalse()
        assertThat(viewModel.state.value.pendingImportUri).isNull()
        assertThat(importDataSource.importCalled).isFalse()
    }

    @Test
    fun `isExporting is true during export operation`() = runTest {
        val exportDataSource = FakeBackupExporter(suspendDuring = 100L)
        val importDataSource = FakeBackupImporter()
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/export.json")

        viewModel.onIntent(SettingsUiIntent.ExportUriReceived(uri))
        assertThat(viewModel.state.value.isExporting).isTrue()
    }

    @Test
    fun `isImporting is true during import operation`() = runTest {
        val exportDataSource = FakeBackupExporter()
        val importDataSource = FakeBackupImporter(suspendDuring = 100L)
        val viewModel = buildViewModel(exportDataSource, importDataSource)

        val uri = Uri.parse("content://test/import.json")
        viewModel.onIntent(SettingsUiIntent.ImportUriReceived(uri))

        viewModel.onIntent(SettingsUiIntent.ConfirmImport)
        assertThat(viewModel.state.value.isImporting).isTrue()
    }

    @Test
    fun `ExportData intent emits LaunchExportPicker effect`() = runTest {
        val viewModel = buildViewModel()

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ExportData)

        assertThat(effectDeferred.await()).isEqualTo(SettingsUiEffect.LaunchExportPicker)
        assertThat(viewModel.state.value.isExporting).isFalse()
    }

    @Test
    fun `ImportData intent emits LaunchImportPicker effect`() = runTest {
        val viewModel = buildViewModel()

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.ImportData)

        assertThat(effectDeferred.await()).isEqualTo(SettingsUiEffect.LaunchImportPicker)
        assertThat(viewModel.state.value.isConfirmDialogVisible).isFalse()
    }

    @Test
    fun `initial state reflects a disabled reminder repository`() = runTest {
        val viewModel = buildViewModel()

        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        assertThat(viewModel.state.value.reminderTime).isEqualTo(LocalTime.of(19, 0))
    }

    @Test
    fun `SetReminderEnabled false persists false and cancels`() = runTest {
        val viewModel = buildViewModel()

        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(false))

        assertThat(reminderRepository.setEnabledCalls).containsExactly(false)
        assertThat(reminderScheduler.cancelCount).isEqualTo(1)
        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
    }

    @Test
    fun `SetReminderEnabled true persists true and schedules with stored time`() = runTest {
        val viewModel = buildViewModel()

        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))

        assertThat(reminderRepository.setEnabledCalls).containsExactly(true)
        assertThat(reminderScheduler.scheduledTimes).containsExactly(StudyReminderSettings.DEFAULT_TIME)
        assertThat(viewModel.state.value.isReminderEnabled).isTrue()
    }

    @Test
    fun `EditReminderTime shows the picker`() = runTest {
        val viewModel = buildViewModel()

        viewModel.onIntent(SettingsUiIntent.EditReminderTime)

        assertThat(viewModel.state.value.isReminderTimePickerVisible).isTrue()
    }

    @Test
    fun `DismissReminderTimePicker hides the picker`() = runTest {
        val viewModel = buildViewModel()
        viewModel.onIntent(SettingsUiIntent.EditReminderTime)

        viewModel.onIntent(SettingsUiIntent.DismissReminderTimePicker)

        assertThat(viewModel.state.value.isReminderTimePickerVisible).isFalse()
    }

    @Test
    fun `SetReminderTime persists the time, schedules once when enabled, and hides the picker`() = runTest {
        val time: LocalTime = LocalTime.of(7, 30)
        val repository = FakeStudyReminderSettingsRepository(
            StudyReminderSettings(isEnabled = true, time = StudyReminderSettings.DEFAULT_TIME),
        )
        val scheduler = RecordingStudyReminderScheduler()
        val syncStudyReminder = SyncStudyReminderUseCase(repository, scheduler)
        val viewModel = SettingsViewModel(
            FakeBackupExporter(),
            FakeBackupImporter(),
            GetStudyReminderSettingsUseCase(repository),
            SetStudyReminderEnabledUseCase(repository, syncStudyReminder),
            SetStudyReminderTimeUseCase(repository, syncStudyReminder),
            FakeDailyNewCardLimitRepository(DailyNewCardLimit.TEN),
            FakeNotificationPermission(),
            GetAccountUseCase(FakeAccountRepository()),
            LinkGoogleAccountUseCase(FakeAccountRepository()),
            FakeGoogleSignInLauncher(),
            GOOGLE_SERVER_CLIENT_ID,
            FakeGenerationCreditsRepository(),
            Clock { testNow },
            testBuildInfo,
            FakeProductAnalytics(),
        )
        viewModel.onIntent(SettingsUiIntent.EditReminderTime)

        viewModel.onIntent(SettingsUiIntent.SetReminderTime(time))

        assertThat(repository.setTimeCalls).containsExactly(time)
        assertThat(scheduler.scheduledTimes).containsExactly(time)
        assertThat(viewModel.state.value.reminderTime).isEqualTo(time)
        assertThat(viewModel.state.value.isReminderTimePickerVisible).isFalse()
    }

    @Test
    fun `enabling the reminder with notifications allowed persists it and emits no effect`() = runTest {
        val viewModel = buildViewModel()
        val effectDeferred = backgroundScope.async { viewModel.effect.first() }

        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))

        val effect: SettingsUiEffect? = withTimeoutOrNull(100) { effectDeferred.await() }
        assertThat(effect).isNull()
        assertThat(reminderRepository.setEnabledCalls).containsExactly(true)
        assertThat(viewModel.state.value.isReminderEnabled).isTrue()
    }

    @Test
    fun `enabling the reminder without notifications allowed asks for permission, keeps the toggle off`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val viewModel = buildViewModel(notificationPermission = notificationPermission)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))

        val effect = effectDeferred.await()
        assertThat(effect).isEqualTo(SettingsUiEffect.RequestNotificationPermission)
        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        assertThat(reminderRepository.setEnabledCalls).isEmpty()
    }

    @Test
    fun `a granted permission after the request enables the reminder and clears the blocked flag`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val viewModel = buildViewModel(notificationPermission = notificationPermission)
        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))
        notificationPermission.granted = true

        viewModel.onIntent(SettingsUiIntent.NotificationPermissionSettled)

        assertThat(viewModel.state.value.isReminderEnabled).isTrue()
        assertThat(viewModel.state.value.isNotificationPermissionGranted).isTrue()
        assertThat(reminderRepository.setEnabledCalls).containsExactly(true)
    }

    @Test
    fun `a denied permission after the request keeps the reminder off and sets the blocked flag`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val viewModel = buildViewModel(notificationPermission = notificationPermission)
        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))

        viewModel.onIntent(SettingsUiIntent.NotificationPermissionSettled)

        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        assertThat(viewModel.state.value.isNotificationPermissionGranted).isFalse()
        assertThat(reminderRepository.setEnabledCalls).isEmpty()
    }

    @Test
    fun `opening settings with an enabled but blocked reminder shows the blocked flag`() = runTest {
        val repository = FakeStudyReminderSettingsRepository(
            StudyReminderSettings(isEnabled = true, time = StudyReminderSettings.DEFAULT_TIME),
        )
        val scheduler = RecordingStudyReminderScheduler()
        val syncStudyReminder = SyncStudyReminderUseCase(repository, scheduler)
        val notificationPermission = FakeNotificationPermission(granted = false)

        val viewModel = SettingsViewModel(
            FakeBackupExporter(),
            FakeBackupImporter(),
            GetStudyReminderSettingsUseCase(repository),
            SetStudyReminderEnabledUseCase(repository, syncStudyReminder),
            SetStudyReminderTimeUseCase(repository, syncStudyReminder),
            FakeDailyNewCardLimitRepository(DailyNewCardLimit.TEN),
            notificationPermission,
            GetAccountUseCase(FakeAccountRepository()),
            LinkGoogleAccountUseCase(FakeAccountRepository()),
            FakeGoogleSignInLauncher(),
            GOOGLE_SERVER_CLIENT_ID,
            FakeGenerationCreditsRepository(),
            Clock { testNow },
            testBuildInfo,
            FakeProductAnalytics(),
        )

        assertThat(viewModel.state.value.isReminderEnabled).isTrue()
        assertThat(viewModel.state.value.isNotificationPermissionGranted).isFalse()
    }

    @Test
    fun `refreshing after granting permission in system settings clears the blocked flag`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val viewModel = buildViewModel(notificationPermission = notificationPermission)
        notificationPermission.granted = true

        viewModel.onIntent(SettingsUiIntent.RefreshNotificationPermission)

        assertThat(viewModel.state.value.isNotificationPermissionGranted).isTrue()
        assertThat(reminderRepository.setEnabledCalls).isEmpty()
        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
    }

    @Test
    fun `asking to open notification settings emits the OpenNotificationSettings effect`() = runTest {
        val viewModel = buildViewModel()

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.OpenNotificationSettings)

        assertThat(effectDeferred.await()).isEqualTo(SettingsUiEffect.OpenNotificationSettings)
    }

    @Test
    fun `the initial state carries the account the repository already knows`() = runTest {
        val anonymous = Account(id = "user-1", isAnonymous = true, email = null)
        val viewModel = buildViewModel(accountRepository = FakeAccountRepository(account = anonymous))

        assertThat(viewModel.state.value.account).isEqualTo(anonymous)
    }

    @Test
    fun `LinkGoogleAccount marks the link as in flight while it awaits Google`() = runTest {
        val googleSignInLauncher = FakeGoogleSignInLauncher(suspendDuring = 100L)
        val viewModel = buildViewModel(googleSignInLauncher = googleSignInLauncher)

        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(viewModel.state.value.isLinkingAccount).isTrue()
    }

    @Test
    fun `LinkGoogleAccount success links the account, stores it and announces the success`() = runTest {
        val linked = Account(id = "user-1", isAnonymous = false, email = "someone@example.com")
        val accountRepository = FakeAccountRepository(linkResult = Result.success(AccountLinkResult.Linked(linked)))
        val googleSignInLauncher = FakeGoogleSignInLauncher(
            result = GoogleSignInResult.Success(idToken = "id-token", rawNonce = "raw-nonce"),
        )
        val viewModel = buildViewModel(
            accountRepository = accountRepository,
            googleSignInLauncher = googleSignInLauncher,
        )

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(effectDeferred.await())
            .isEqualTo(SettingsUiEffect.ShowSuccess(R.string.settings_google_link_success))
        assertThat(accountRepository.linkCalls).containsExactly("id-token" to "raw-nonce")
        assertThat(viewModel.state.value.account).isEqualTo(linked)
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `switching to an existing Google account reports the signed-in email`() = runTest {
        val owner = Account(id = "user-2", isAnonymous = false, email = "owner@example.com")
        val accountRepository = FakeAccountRepository(
            linkResult = Result.success(AccountLinkResult.SwitchedToExisting(owner)),
        )
        val googleSignInLauncher = FakeGoogleSignInLauncher(
            result = GoogleSignInResult.Success(idToken = "id-token", rawNonce = "raw-nonce"),
        )
        val viewModel = buildViewModel(
            accountRepository = accountRepository,
            googleSignInLauncher = googleSignInLauncher,
        )

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(effectDeferred.await())
            .isEqualTo(SettingsUiEffect.ShowSuccess(R.string.settings_google_signed_in_as, "owner@example.com"))
        assertThat(viewModel.state.value.account).isEqualTo(owner)
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `link intent is ignored once the account is linked`() = runTest {
        val linked = Account(id = "user-1", isAnonymous = false, email = "someone@example.com")
        val googleSignInLauncher = FakeGoogleSignInLauncher()
        val viewModel = buildViewModel(
            accountRepository = FakeAccountRepository(account = linked),
            googleSignInLauncher = googleSignInLauncher,
        )
        assertThat(viewModel.state.value.account).isEqualTo(linked)

        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(googleSignInLauncher.signInCalls).isEmpty()
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `a failing link announces the error and stops the in flight link`() = runTest {
        val accountRepository = FakeAccountRepository(linkResult = Result.failure(Exception("link failed")))
        val googleSignInLauncher = FakeGoogleSignInLauncher(
            result = GoogleSignInResult.Success(idToken = "id-token", rawNonce = "raw-nonce"),
        )
        val viewModel = buildViewModel(
            accountRepository = accountRepository,
            googleSignInLauncher = googleSignInLauncher,
        )

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        val effect = effectDeferred.await()
        assertThat(effect).isInstanceOf(SettingsUiEffect.ShowError::class.java)
        assertThat((effect as SettingsUiEffect.ShowError).messageRes)
            .isEqualTo(R.string.settings_google_link_failed)
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `LinkGoogleAccount cancelled by the user clears the in flight flag and emits no effect`() = runTest {
        val googleSignInLauncher = FakeGoogleSignInLauncher(result = GoogleSignInResult.Cancelled)
        val viewModel = buildViewModel(googleSignInLauncher = googleSignInLauncher)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        val effect: SettingsUiEffect? = withTimeoutOrNull(100) { effectDeferred.await() }
        assertThat(effect).isNull()
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `LinkGoogleAccount with no credentials on the device clears the flag and announces it`() = runTest {
        val googleSignInLauncher = FakeGoogleSignInLauncher(result = GoogleSignInResult.NoCredentials)
        val viewModel = buildViewModel(googleSignInLauncher = googleSignInLauncher)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(effectDeferred.await())
            .isEqualTo(SettingsUiEffect.ShowError(R.string.settings_google_no_credentials))
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `LinkGoogleAccount failing to reach the credential sheet clears the flag and announces it`() = runTest {
        val googleSignInLauncher = FakeGoogleSignInLauncher(
            result = GoogleSignInResult.Failure(IllegalStateException("boom")),
        )
        val viewModel = buildViewModel(googleSignInLauncher = googleSignInLauncher)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.LinkGoogleAccount)

        assertThat(effectDeferred.await())
            .isEqualTo(SettingsUiEffect.ShowError(R.string.settings_google_link_failed))
        assertThat(viewModel.state.value.isLinkingAccount).isFalse()
    }

    @Test
    fun `a recorded generation credits reading reaches the state`() = runTest {
        val credits = GenerationCredits(remaining = 12, resetAt = Instant.parse("2026-09-11T00:00:00Z"))
        val viewModel = buildViewModel(generationCredits = FakeGenerationCreditsRepository(credits))

        runCurrent()

        assertThat(viewModel.state.value.generationCredits).isEqualTo(credits)
    }

    @Test
    fun `a reading whose reset has already passed leaves the balance unknown`() = runTest {
        val credits = GenerationCredits(remaining = 12, resetAt = Instant.parse("2026-09-10T00:00:00Z"))
        val viewModel = buildViewModel(generationCredits = FakeGenerationCreditsRepository(credits))

        runCurrent()

        assertThat(viewModel.state.value.generationCredits).isNull()
    }

    @Test
    fun `the initial state carries the injected build info`() = runTest {
        val viewModel = buildViewModel(buildInfo = testBuildInfo)

        assertThat(viewModel.state.value.buildInfo).isEqualTo(testBuildInfo)
    }

    @Test
    fun `copy build info emits the clipboard effect with the build label`() = runTest {
        val viewModel = buildViewModel(buildInfo = testBuildInfo)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.CopyBuildInfo)

        assertThat(effectDeferred.await())
            .isEqualTo(SettingsUiEffect.CopyToClipboard("1.0.0 (142) · abc1234"))
    }

    @Test
    fun `init loads the stored daily new card limit`() = runTest {
        val viewModel = buildViewModel(
            dailyNewCardLimit = FakeDailyNewCardLimitRepository(DailyNewCardLimit.THIRTY),
        )

        assertThat(viewModel.state.value.dailyNewCardLimit).isEqualTo(DailyNewCardLimit.THIRTY)
    }

    @Test
    fun `DailyNewCardLimitSelected persists and updates state`() = runTest {
        val repository = FakeDailyNewCardLimitRepository(DailyNewCardLimit.TEN)
        val viewModel = buildViewModel(dailyNewCardLimit = repository)

        viewModel.onIntent(SettingsUiIntent.DailyNewCardLimitSelected(DailyNewCardLimit.TWENTY))

        assertThat(repository.get()).isEqualTo(DailyNewCardLimit.TWENTY)
        assertThat(viewModel.state.value.dailyNewCardLimit).isEqualTo(DailyNewCardLimit.TWENTY)
    }

    @Test
    fun `DailyNewCardLimitSelected tracks the selected limit`() = runTest {
        val analytics = FakeProductAnalytics()
        val viewModel = buildViewModel(productAnalytics = analytics)

        viewModel.onIntent(SettingsUiIntent.DailyNewCardLimitSelected(DailyNewCardLimit.TWENTY))

        assertThat(analytics.events)
            .containsExactly(ProductEvent.DailyNewCardLimitSelected(DailyNewCardLimit.TWENTY.cards))
    }

    @Test
    fun `disabling the reminder never asks for the permission`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val viewModel = buildViewModel(notificationPermission = notificationPermission)

        val effectDeferred = backgroundScope.async { viewModel.effect.first() }
        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(false))

        val effect: SettingsUiEffect? = withTimeoutOrNull(100) { effectDeferred.await() }
        assertThat(effect).isNull()
        assertThat(reminderRepository.setEnabledCalls).containsExactly(false)
        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
    }

    @Test
    fun `the initial state carries the persisted daily words settings`() = runTest {
        val persisted = DailyWordsSettings(
            isEnabled = false,
            time = LocalTime.of(8, 15),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
        )
        val viewModel: SettingsViewModel = buildViewModel(
            dailyWordsRepository = FakeDailyWordsSettingsRepository(persisted),
        )

        assertThat(viewModel.state.value.isDailyWordsEnabled).isFalse()
        assertThat(viewModel.state.value.dailyWordsTime).isEqualTo(LocalTime.of(8, 15))
        assertThat(viewModel.state.value.dailyWordsDays).containsExactly(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
    }

    @Test
    fun `turning daily words on persists it and schedules the stored time`() = runTest {
        val repository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT.copy(isEnabled = false))
        val viewModel: SettingsViewModel = buildViewModel(dailyWordsRepository = repository)

        viewModel.onIntent(SettingsUiIntent.SetDailyWordsEnabled(true))

        assertThat(repository.setEnabledCalls).containsExactly(true)
        assertThat(dailyWordsScheduler.scheduledTimes).containsExactly(DailyWordsSettings.DEFAULT_TIME)
        assertThat(viewModel.state.value.isDailyWordsEnabled).isTrue()
    }

    @Test
    fun `turning daily words off persists it and cancels without asking for permission`() = runTest {
        val viewModel: SettingsViewModel = buildViewModel(
            notificationPermission = FakeNotificationPermission(granted = false),
        )
        val effectDeferred: Deferred<SettingsUiEffect> = backgroundScope.async { viewModel.effect.first() }

        viewModel.onIntent(SettingsUiIntent.SetDailyWordsEnabled(false))

        val effect: SettingsUiEffect? = withTimeoutOrNull(100) { effectDeferred.await() }
        assertThat(effect).isNull()
        assertThat(dailyWordsRepository.setEnabledCalls).containsExactly(false)
        assertThat(dailyWordsScheduler.cancelCount).isEqualTo(1)
        assertThat(viewModel.state.value.isDailyWordsEnabled).isFalse()
    }

    @Test
    fun `setting the daily words time persists it, reschedules and hides the picker`() = runTest {
        val time: LocalTime = LocalTime.of(7, 45)
        val viewModel: SettingsViewModel = buildViewModel()
        viewModel.onIntent(SettingsUiIntent.EditDailyWordsTime)
        assertThat(viewModel.state.value.isDailyWordsTimePickerVisible).isTrue()

        viewModel.onIntent(SettingsUiIntent.SetDailyWordsTime(time))

        assertThat(dailyWordsRepository.setTimeCalls).containsExactly(time)
        assertThat(dailyWordsScheduler.scheduledTimes).containsExactly(time)
        assertThat(viewModel.state.value.dailyWordsTime).isEqualTo(time)
        assertThat(viewModel.state.value.isDailyWordsTimePickerVisible).isFalse()
    }

    @Test
    fun `dismissing the daily words time picker hides it without persisting`() = runTest {
        val viewModel: SettingsViewModel = buildViewModel()
        viewModel.onIntent(SettingsUiIntent.EditDailyWordsTime)

        viewModel.onIntent(SettingsUiIntent.DismissDailyWordsTimePicker)

        assertThat(viewModel.state.value.isDailyWordsTimePickerVisible).isFalse()
        assertThat(dailyWordsRepository.setTimeCalls).isEmpty()
    }

    @Test
    fun `deselecting a weekday persists the remaining days and reschedules`() = runTest {
        val viewModel: SettingsViewModel = buildViewModel()
        val remaining: Set<DayOfWeek> = DailyWordsSettings.DEFAULT_DAYS - DayOfWeek.SUNDAY

        viewModel.onIntent(SettingsUiIntent.ToggleDailyWordsDay(DayOfWeek.SUNDAY))

        assertThat(dailyWordsRepository.setDaysCalls).containsExactly(remaining)
        assertThat(dailyWordsScheduler.scheduledTimes).containsExactly(DailyWordsSettings.DEFAULT_TIME)
        assertThat(viewModel.state.value.dailyWordsDays).isEqualTo(remaining)
    }

    @Test
    fun `selecting a weekday adds it to the persisted days`() = runTest {
        val repository = FakeDailyWordsSettingsRepository(
            DailyWordsSettings.DEFAULT.copy(days = setOf(DayOfWeek.MONDAY)),
        )
        val viewModel: SettingsViewModel = buildViewModel(dailyWordsRepository = repository)

        viewModel.onIntent(SettingsUiIntent.ToggleDailyWordsDay(DayOfWeek.TUESDAY))

        assertThat(repository.setDaysCalls).containsExactly(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY))
        assertThat(viewModel.state.value.dailyWordsDays).containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)
    }

    @Test
    fun `the last selected weekday cannot be deselected`() = runTest {
        val repository = FakeDailyWordsSettingsRepository(
            DailyWordsSettings.DEFAULT.copy(days = setOf(DayOfWeek.MONDAY)),
        )
        val viewModel: SettingsViewModel = buildViewModel(dailyWordsRepository = repository)

        viewModel.onIntent(SettingsUiIntent.ToggleDailyWordsDay(DayOfWeek.MONDAY))

        assertThat(viewModel.state.value.dailyWordsDays).containsExactly(DayOfWeek.MONDAY)
        assertThat(repository.get().days).containsExactly(DayOfWeek.MONDAY)
        assertThat(repository.setDaysCalls).isEmpty()
        assertThat(dailyWordsScheduler.scheduledTimes).isEmpty()
        assertThat(dailyWordsScheduler.cancelCount).isEqualTo(0)
    }

    @Test
    fun `turning daily words on without permission asks for it and does not persist`() = runTest {
        val repository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT.copy(isEnabled = false))
        val viewModel: SettingsViewModel = buildViewModel(
            notificationPermission = FakeNotificationPermission(granted = false),
            dailyWordsRepository = repository,
        )
        val effectDeferred: Deferred<SettingsUiEffect> = backgroundScope.async { viewModel.effect.first() }

        viewModel.onIntent(SettingsUiIntent.SetDailyWordsEnabled(true))

        assertThat(effectDeferred.await()).isEqualTo(SettingsUiEffect.RequestNotificationPermission)
        assertThat(repository.setEnabledCalls).isEmpty()
        assertThat(viewModel.state.value.isDailyWordsEnabled).isFalse()
    }

    @Test
    fun `a granted permission after the daily words request enables daily words only`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val repository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT.copy(isEnabled = false))
        val viewModel: SettingsViewModel = buildViewModel(
            notificationPermission = notificationPermission,
            dailyWordsRepository = repository,
        )
        viewModel.onIntent(SettingsUiIntent.SetDailyWordsEnabled(true))
        notificationPermission.granted = true

        viewModel.onIntent(SettingsUiIntent.NotificationPermissionSettled)

        assertThat(repository.setEnabledCalls).containsExactly(true)
        assertThat(dailyWordsScheduler.scheduledTimes).containsExactly(DailyWordsSettings.DEFAULT_TIME)
        assertThat(viewModel.state.value.isDailyWordsEnabled).isTrue()
        assertThat(reminderRepository.setEnabledCalls).isEmpty()
        assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        assertThat(viewModel.state.value.pendingNotificationPermission).isNull()
    }

    @Test
    fun `a granted permission after the reminder request leaves daily words untouched`() = runTest {
        val notificationPermission = FakeNotificationPermission(granted = false)
        val repository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT.copy(isEnabled = false))
        val viewModel: SettingsViewModel = buildViewModel(
            notificationPermission = notificationPermission,
            dailyWordsRepository = repository,
        )
        viewModel.onIntent(SettingsUiIntent.SetReminderEnabled(true))
        notificationPermission.granted = true

        viewModel.onIntent(SettingsUiIntent.NotificationPermissionSettled)

        assertThat(reminderRepository.setEnabledCalls).containsExactly(true)
        assertThat(repository.setEnabledCalls).isEmpty()
        assertThat(viewModel.state.value.isDailyWordsEnabled).isFalse()
        assertThat(viewModel.state.value.pendingNotificationPermission).isNull()
    }
}

private class FakeBackupExporter(
    private val result: Result<Unit> = Result.success(Unit),
    private val suspendDuring: Long = 0L,
) : BackupExporter {

    var exportCalled = false

    override suspend fun export(outputUri: Uri): Result<Unit> {
        exportCalled = true
        if (suspendDuring > 0) kotlinx.coroutines.delay(suspendDuring)
        return result
    }
}

private class FakeBackupImporter(
    private val result: Result<Unit> = Result.success(Unit),
    private val suspendDuring: Long = 0L,
) : BackupImporter {

    var importCalled = false

    override suspend fun import(inputUri: Uri): Result<Unit> {
        importCalled = true
        if (suspendDuring > 0) kotlinx.coroutines.delay(suspendDuring)
        return result
    }
}

private class FakeStudyReminderSettingsRepository(
    private var settings: StudyReminderSettings,
) : StudyReminderSettingsRepository {

    var setEnabledCalls: List<Boolean> = emptyList()
        private set

    var setTimeCalls: List<LocalTime> = emptyList()
        private set

    override fun get(): StudyReminderSettings = settings

    override fun setEnabled(isEnabled: Boolean) {
        settings = settings.copy(isEnabled = isEnabled)
        setEnabledCalls = setEnabledCalls + isEnabled
    }

    override fun setTime(time: LocalTime) {
        settings = settings.copy(time = time)
        setTimeCalls = setTimeCalls + time
    }
}

private class FakeDailyNewCardLimitRepository(
    private var limit: DailyNewCardLimit,
) : DailyNewCardLimitRepository {

    override fun get(): DailyNewCardLimit = limit

    override fun set(limit: DailyNewCardLimit) {
        this.limit = limit
    }
}

private class RecordingStudyReminderScheduler : StudyReminderScheduler {

    var scheduledTimes: List<LocalTime> = emptyList()
        private set

    var keepingLateRunTimes: List<LocalTime> = emptyList()
        private set

    var cancelCount: Int = 0
        private set

    override fun schedule(time: LocalTime) {
        scheduledTimes = scheduledTimes + time
    }

    override fun scheduleKeepingLateRun(time: LocalTime) {
        keepingLateRunTimes = keepingLateRunTimes + time
    }

    override fun cancel() {
        cancelCount += 1
    }
}

private class FakeNotificationPermission(var granted: Boolean = true) : NotificationPermission {

    override fun isGranted(): Boolean = granted
}

private class FakeAccountRepository(
    private val account: Account? = null,
    private val linkResult: Result<AccountLinkResult> = Result.success(
        AccountLinkResult.Linked(Account(id = "user-1", isAnonymous = false, email = "someone@example.com")),
    ),
) : AccountRepository {

    var linkCalls: List<Pair<String, String>> = emptyList()
        private set

    override suspend fun currentAccount(): Account? = account

    override suspend fun linkGoogleAccount(idToken: String, rawNonce: String): AccountLinkResult {
        linkCalls = linkCalls + (idToken to rawNonce)
        return linkResult.getOrThrow()
    }
}

private class FakeGenerationCreditsRepository(
    initial: GenerationCredits? = null,
) : GenerationCreditsRepository {

    private val stored: MutableStateFlow<GenerationCredits?> = MutableStateFlow(initial)

    override fun observe(): Flow<GenerationCredits?> = stored

    override suspend fun record(credits: GenerationCredits) {
        stored.value = credits
    }
}

private class FakeGoogleSignInLauncher(
    private val result: GoogleSignInResult = GoogleSignInResult.Success(idToken = "id-token", rawNonce = "raw-nonce"),
    private val suspendDuring: Long = 0L,
) : GoogleSignInLauncher {

    var signInCalls: List<String> = emptyList()
        private set

    override suspend fun signIn(serverClientId: String): GoogleSignInResult {
        signInCalls = signInCalls + serverClientId
        if (suspendDuring > 0) kotlinx.coroutines.delay(suspendDuring)
        return result
    }
}

private class FakeDailyWordsSettingsRepository(
    private var settings: DailyWordsSettings,
) : DailyWordsSettingsRepository {

    var setEnabledCalls: List<Boolean> = emptyList()
        private set

    var setTimeCalls: List<LocalTime> = emptyList()
        private set

    var setDaysCalls: List<Set<DayOfWeek>> = emptyList()
        private set

    override fun get(): DailyWordsSettings = settings

    override fun setEnabled(isEnabled: Boolean) {
        settings = settings.copy(isEnabled = isEnabled)
        setEnabledCalls = setEnabledCalls + isEnabled
    }

    override fun setTime(time: LocalTime) {
        settings = settings.copy(time = time)
        setTimeCalls = setTimeCalls + time
    }

    override fun setDays(days: Set<DayOfWeek>) {
        settings = settings.copy(days = days)
        setDaysCalls = setDaysCalls + listOf(days)
    }
}

private class RecordingDailyWordsScheduler : DailyWordsScheduler {

    var scheduledTimes: List<LocalTime> = emptyList()
        private set

    var keepingLateRunTimes: List<LocalTime> = emptyList()
        private set

    var cancelCount: Int = 0
        private set

    override fun schedule(time: LocalTime) {
        scheduledTimes = scheduledTimes + time
    }

    override fun scheduleKeepingLateRun(time: LocalTime) {
        keepingLateRunTimes = keepingLateRunTimes + time
    }

    override fun cancel() {
        cancelCount += 1
    }
}

@Suppress("LongParameterList")
private fun SettingsViewModel(
    exportDataSource: BackupExporter,
    importDataSource: BackupImporter,
    getStudyReminderSettings: GetStudyReminderSettingsUseCase,
    setStudyReminderEnabled: SetStudyReminderEnabledUseCase,
    setStudyReminderTime: SetStudyReminderTimeUseCase,
    dailyNewCardLimit: DailyNewCardLimitRepository,
    notificationPermission: NotificationPermission,
    getAccount: GetAccountUseCase,
    linkGoogleAccountUseCase: LinkGoogleAccountUseCase,
    googleSignInLauncher: GoogleSignInLauncher,
    googleServerClientId: String,
    generationCredits: GenerationCreditsRepository,
    clock: Clock,
    buildInfo: BuildInfo,
    productAnalytics: FakeProductAnalytics,
): SettingsViewModel {
    val dailyWordsRepository = FakeDailyWordsSettingsRepository(DailyWordsSettings.DEFAULT)
    val syncDailyWords = SyncDailyWordsUseCase(dailyWordsRepository, RecordingDailyWordsScheduler())
    return SettingsViewModel(
        exportDataSource = exportDataSource,
        importDataSource = importDataSource,
        getStudyReminderSettings = getStudyReminderSettings,
        setStudyReminderEnabled = setStudyReminderEnabled,
        setStudyReminderTime = setStudyReminderTime,
        getDailyWordsSettings = GetDailyWordsSettingsUseCase(dailyWordsRepository),
        setDailyWordsEnabledUseCase = SetDailyWordsEnabledUseCase(dailyWordsRepository, syncDailyWords),
        setDailyWordsTimeUseCase = SetDailyWordsTimeUseCase(dailyWordsRepository, syncDailyWords),
        toggleDailyWordsDayUseCase = ToggleDailyWordsDayUseCase(dailyWordsRepository, syncDailyWords),
        dailyNewCardLimit = dailyNewCardLimit,
        notificationPermission = notificationPermission,
        getAccount = getAccount,
        linkGoogleAccountUseCase = linkGoogleAccountUseCase,
        googleSignInLauncher = googleSignInLauncher,
        googleServerClientId = googleServerClientId,
        generationCredits = generationCredits,
        clock = clock,
        buildInfo = buildInfo,
        productAnalytics = productAnalytics,
    )
}
