package com.emm.hello.di.shared

import com.emm.domain.dailywords.DailyWordsScheduler
import com.emm.domain.dailywords.PrepareScheduledDailyWordsUseCase
import com.emm.domain.dailywords.SyncDailyWordsOnStartUseCase
import com.emm.domain.flashcard.CountDueFlashcardsUseCase
import com.emm.domain.reminder.StudyReminderScheduler
import com.emm.domain.reminder.SyncStudyReminderOnStartUseCase
import com.emm.domain.suggestion.PrepareDailyWordsUseCase
import com.emm.hello.notifications.NotificationPermission
import com.emm.hello.notifications.SystemNotificationPermission
import com.emm.hello.notifications.WorkManagerDailyWordsScheduler
import com.emm.hello.notifications.WorkManagerStudyReminderScheduler
import java.time.ZoneId
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val notificationsModule: Module = module {
    single<NotificationPermission> { SystemNotificationPermission(androidContext()) }

    single<StudyReminderScheduler> { WorkManagerStudyReminderScheduler(androidContext(), get()) }
    factoryOf(::SyncStudyReminderOnStartUseCase)
    factoryOf(::CountDueFlashcardsUseCase)

    single<DailyWordsScheduler> { WorkManagerDailyWordsScheduler(androidContext(), get()) }
    factoryOf(::SyncDailyWordsOnStartUseCase)
    factoryOf(::PrepareDailyWordsUseCase)
    factory { PrepareScheduledDailyWordsUseCase(get(), get(), get(), ZoneId.systemDefault()) }
}
