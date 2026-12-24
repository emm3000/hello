package com.emm.hello.di

import com.emm.domain.dailywords.DailyWordsScheduler
import com.emm.domain.dailywords.SyncDailyWordsOnStartUseCase
import com.emm.domain.dailywords.SyncDailyWordsUseCase
import com.emm.domain.reminder.StudyReminderScheduler
import com.emm.domain.reminder.SyncStudyReminderOnStartUseCase
import com.emm.domain.reminder.SyncStudyReminderUseCase
import com.emm.hello.notifications.WorkManagerDailyWordsScheduler
import com.emm.hello.notifications.WorkManagerStudyReminderScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf

fun Module.notificationSchedules() {
    single<StudyReminderScheduler> { WorkManagerStudyReminderScheduler(androidContext(), get()) }
    single<DailyWordsScheduler> { WorkManagerDailyWordsScheduler(androidContext(), get()) }
    factoryOf(::SyncStudyReminderUseCase)
    factoryOf(::SyncStudyReminderOnStartUseCase)
    factoryOf(::SyncDailyWordsUseCase)
    factoryOf(::SyncDailyWordsOnStartUseCase)
}
