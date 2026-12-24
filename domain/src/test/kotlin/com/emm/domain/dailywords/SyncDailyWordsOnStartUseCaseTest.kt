package com.emm.domain.dailywords

import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncDailyWordsOnStartUseCaseTest {

    private val scheduler = RecordingDailyWordsScheduler()

    @Test
    fun `enabled with a selected day schedules the settings time without moving a late run`() {
        val time: LocalTime = LocalTime.of(7, 45)

        syncOnStart(DailyWordsSettings(isEnabled = true, time = time, days = setOf(DayOfWeek.MONDAY)))

        assertEquals(listOf(time), scheduler.keepingLateRunTimes)
        assertEquals(emptyList<LocalTime>(), scheduler.scheduledTimes)
        assertEquals(0, scheduler.cancelCount)
    }

    @Test
    fun `disabled cancels and never schedules`() {
        syncOnStart(DailyWordsSettings.DEFAULT.copy(isEnabled = false))

        assertOnlyCancelled()
    }

    @Test
    fun `enabled with no selected day cancels and never schedules`() {
        syncOnStart(DailyWordsSettings.DEFAULT.copy(days = emptySet()))

        assertOnlyCancelled()
    }

    private fun assertOnlyCancelled() {
        assertEquals(emptyList<LocalTime>(), scheduler.keepingLateRunTimes)
        assertEquals(emptyList<LocalTime>(), scheduler.scheduledTimes)
        assertEquals(1, scheduler.cancelCount)
    }

    private fun syncOnStart(settings: DailyWordsSettings) {
        SyncDailyWordsOnStartUseCase(FakeDailyWordsSettingsRepository(settings), scheduler)()
    }
}
