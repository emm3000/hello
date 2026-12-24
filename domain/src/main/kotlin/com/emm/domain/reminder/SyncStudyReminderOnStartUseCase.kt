package com.emm.domain.reminder

class SyncStudyReminderOnStartUseCase(
    private val repository: StudyReminderSettingsRepository,
    private val scheduler: StudyReminderScheduler,
) {

    operator fun invoke() {
        val settings: StudyReminderSettings = repository.get()
        if (settings.isEnabled) {
            scheduler.scheduleKeepingLateRun(settings.time)
        } else {
            scheduler.cancel()
        }
    }
}
