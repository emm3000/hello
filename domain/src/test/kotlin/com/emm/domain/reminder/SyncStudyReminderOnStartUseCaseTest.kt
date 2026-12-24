package com.emm.domain.reminder

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncStudyReminderOnStartUseCaseTest {

    private val time: LocalTime = LocalTime.of(8, 30)
    private val scheduler = RecordingStudyReminderScheduler()

    @Test
    fun `enabled schedules the settings time without moving a late run`() {
        syncOnStart(StudyReminderSettings(isEnabled = true, time = time))

        assertEquals(listOf(time), scheduler.keepingLateRunTimes)
        assertEquals(emptyList<LocalTime>(), scheduler.scheduledTimes)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun `disabled cancels and never schedules`() {
        syncOnStart(StudyReminderSettings(isEnabled = false, time = time))

        assertEquals(emptyList<LocalTime>(), scheduler.keepingLateRunTimes)
        assertEquals(emptyList<LocalTime>(), scheduler.scheduledTimes)
        assertEquals(1, scheduler.cancelCount)
    }

    private fun syncOnStart(settings: StudyReminderSettings) {
        SyncStudyReminderOnStartUseCase(FakeStudyReminderSettingsRepository(settings), scheduler)()
    }
}
