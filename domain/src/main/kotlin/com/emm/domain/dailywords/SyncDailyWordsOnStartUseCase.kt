package com.emm.domain.dailywords

class SyncDailyWordsOnStartUseCase(
    private val repository: DailyWordsSettingsRepository,
    private val scheduler: DailyWordsScheduler,
) {

    operator fun invoke() {
        val settings: DailyWordsSettings = repository.get()
        if (settings.shouldSchedule) {
            scheduler.scheduleKeepingLateRun(settings.time)
        } else {
            scheduler.cancel()
        }
    }
}
