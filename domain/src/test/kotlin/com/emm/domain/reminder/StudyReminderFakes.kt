package com.emm.domain.reminder

import java.time.LocalTime

class FakeStudyReminderSettingsRepository(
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

class RecordingStudyReminderScheduler : StudyReminderScheduler {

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
