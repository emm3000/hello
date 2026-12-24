package com.emm.hello.notifications

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Test

class StudyReminderScheduleTest {

    private val now: ZonedDateTime = ZonedDateTime.of(2026, 9, 6, 10, 0, 0, 0, ZoneId.of("America/Lima"))

    @Test
    fun `target later today returns today at that time`() {
        val occurrence: ZonedDateTime = nextOccurrence(LocalTime.of(19, 0), now)

        assertThat(occurrence).isEqualTo(ZonedDateTime.of(2026, 9, 6, 19, 0, 0, 0, ZoneId.of("America/Lima")))
    }

    @Test
    fun `target earlier today rolls over to tomorrow`() {
        val occurrence: ZonedDateTime = nextOccurrence(LocalTime.of(9, 0), now)

        assertThat(occurrence).isEqualTo(ZonedDateTime.of(2026, 9, 7, 9, 0, 0, 0, ZoneId.of("America/Lima")))
    }

    @Test
    fun `target exactly now rolls over to tomorrow`() {
        val occurrence: ZonedDateTime = nextOccurrence(LocalTime.of(10, 0), now)

        assertThat(occurrence).isEqualTo(ZonedDateTime.of(2026, 9, 7, 10, 0, 0, 0, ZoneId.of("America/Lima")))
    }

    @Test
    fun `a run that is seconds late is kept`() {
        assertThat(isLateRunPendingAt("2026-09-06T19:00:00.246", pinned = "2026-09-06T19:00:00")).isTrue()
    }

    @Test
    fun `a run just under six hours late is kept`() {
        assertThat(isLateRunPendingAt("2026-09-07T00:59:59", pinned = "2026-09-06T19:00:00")).isTrue()
    }

    @Test
    fun `a run six hours late or more is dropped`() {
        assertThat(isLateRunPendingAt("2026-09-07T01:00:00", pinned = "2026-09-06T19:00:00")).isFalse()
        assertThat(isLateRunPendingAt("2026-09-07T01:00:01", pinned = "2026-09-06T19:00:00")).isFalse()
    }

    @Test
    fun `a run pinned slightly after the chosen time is kept`() {
        assertThat(isLateRunPendingAt("2026-09-06T19:00:02", pinned = "2026-09-06T19:00:05")).isTrue()
    }

    @Test
    fun `a run that already happened today is not late`() {
        assertThat(isLateRunPendingAt("2026-09-06T19:30:00", pinned = "2026-09-07T19:00:05")).isFalse()
    }

    @Test
    fun `a run pinned later today at the chosen time is not late`() {
        assertThat(isLateRunPendingAt("2026-09-06T10:00:00", pinned = "2026-09-06T19:00:00")).isFalse()
    }

    @Test
    fun `a run pinned at the hour of another time zone is not late`() {
        val pinnedInMadrid: Instant = ZonedDateTime.parse("2026-09-06T19:00:00+02:00[Europe/Madrid]").toInstant()

        assertThat(isLateRunPending(LocalTime.of(19, 0), limaTime("2026-09-06T20:00:00"), pinnedInMadrid)).isFalse()
    }

    @Test
    fun `a run still ahead at the hour of the previous time zone is not late`() {
        val pinnedInLima: Instant = limaTime("2026-09-06T19:00:00").toInstant()
        val eveningInMadrid: ZonedDateTime = ZonedDateTime.parse("2026-09-06T20:00:00+02:00[Europe/Madrid]")

        assertThat(isLateRunPending(LocalTime.of(19, 0), eveningInMadrid, pinnedInLima)).isFalse()
    }

    @Test
    fun `a run chosen for the last minute of the day is kept after midnight`() {
        val isLate: Boolean = isLateRunPendingAt(
            now = "2026-09-07T00:00:05",
            pinned = "2026-09-06T23:59:00",
            target = LocalTime.of(23, 59),
        )

        assertThat(isLate).isTrue()
    }

    @Test
    fun `no existing work is not late`() {
        assertThat(isLateRunPending(LocalTime.of(19, 0), limaTime("2026-09-06T19:00:01"), pinnedRun = null)).isFalse()
    }

    private fun isLateRunPendingAt(
        now: String,
        pinned: String,
        target: LocalTime = LocalTime.of(19, 0),
    ): Boolean = isLateRunPending(target, limaTime(now), limaTime(pinned).toInstant())

    private fun limaTime(dateTime: String): ZonedDateTime =
        LocalDateTime.parse(dateTime).atZone(ZoneId.of("America/Lima"))
}
