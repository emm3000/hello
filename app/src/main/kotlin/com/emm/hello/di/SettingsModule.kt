package com.emm.hello.di

import com.emm.data.export.BackupExporter
import com.emm.data.export.BackupImporter
import com.emm.data.export.ExportBackupDataSource
import com.emm.data.export.ImportBackupDataSource
import com.emm.data.remote.SupabaseAccountRepository
import com.emm.domain.account.AccountRepository
import com.emm.domain.account.GetAccountUseCase
import com.emm.domain.account.LinkGoogleAccountUseCase
import com.emm.domain.dailywords.GetDailyWordsSettingsUseCase
import com.emm.domain.dailywords.SetDailyWordsEnabledUseCase
import com.emm.domain.dailywords.SetDailyWordsTimeUseCase
import com.emm.domain.dailywords.SyncDailyWordsUseCase
import com.emm.domain.dailywords.ToggleDailyWordsDayUseCase
import com.emm.domain.reminder.GetStudyReminderSettingsUseCase
import com.emm.domain.reminder.SetStudyReminderEnabledUseCase
import com.emm.domain.reminder.SetStudyReminderTimeUseCase
import com.emm.domain.reminder.SyncStudyReminderUseCase
import com.emm.hello.BuildConfig
import com.emm.hello.R
import com.emm.hello.core.auth.ActivityGoogleSignInLauncher
import com.emm.hello.core.auth.GoogleCredentialClient
import com.emm.hello.core.auth.GoogleSignInLauncher
import com.emm.hello.newfeatures.settings.BuildInfo
import com.emm.hello.newfeatures.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val settingsModule: Module = module {
    single { androidContext().contentResolver }
    factoryOf(::ExportBackupDataSource) bind BackupExporter::class
    factoryOf(::ImportBackupDataSource) bind BackupImporter::class

    single { GoogleCredentialClient() }
    single<GoogleSignInLauncher> { ActivityGoogleSignInLauncher(activityHolder = get(), client = get()) }
    single<AccountRepository> { SupabaseAccountRepository(auth = get(), sessionInitializer = get()) }
    factoryOf(::GetAccountUseCase)
    factoryOf(::LinkGoogleAccountUseCase)

    factoryOf(::GetStudyReminderSettingsUseCase)
    factoryOf(::SetStudyReminderEnabledUseCase)
    factoryOf(::SetStudyReminderTimeUseCase)
    factoryOf(::SyncStudyReminderUseCase)

    factoryOf(::GetDailyWordsSettingsUseCase)
    factoryOf(::SetDailyWordsEnabledUseCase)
    factoryOf(::SetDailyWordsTimeUseCase)
    factoryOf(::ToggleDailyWordsDayUseCase)
    factoryOf(::SyncDailyWordsUseCase)

    single {
        BuildInfo(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            commit = BuildConfig.GIT_COMMIT,
        )
    }
    viewModel {
        SettingsViewModel(
            exportDataSource = get(),
            importDataSource = get(),
            getStudyReminderSettings = get(),
            setStudyReminderEnabled = get(),
            setStudyReminderTime = get(),
            getDailyWordsSettings = get(),
            setDailyWordsEnabledUseCase = get(),
            setDailyWordsTimeUseCase = get(),
            toggleDailyWordsDayUseCase = get(),
            dailyNewCardLimit = get(),
            notificationPermission = get(),
            getAccount = get(),
            linkGoogleAccountUseCase = get(),
            googleSignInLauncher = get(),
            googleServerClientId = androidContext().getString(R.string.default_web_client_id),
            generationCredits = get(),
            clock = get(),
            buildInfo = get(),
            productAnalytics = get(),
        )
    }
}
