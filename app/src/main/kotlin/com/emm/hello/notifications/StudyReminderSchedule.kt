package com.emm.hello.notifications

import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

private const val LATE_RUN_LIMIT_HOURS = 6L

internal fun nextOccurrence(target: LocalTime, now: ZonedDateTime): ZonedDateTime {
    val todayAtTarget: ZonedDateTime = now.with(target)
    return if (todayAtTarget.isAfter(now)) todayAtTarget else todayAtTarget.plusDays(1)
}

internal fun isLateRunPending(target: LocalTime, now: ZonedDateTime, pinnedRun: Instant?): Boolean {
    if (pinnedRun == null) return false
    val lastOccurrence: ZonedDateTime = nextOccurrence(target, now).minusDays(1)
    val lateLimit: ZonedDateTime = lastOccurrence.plusHours(LATE_RUN_LIMIT_HOURS)
    val belongsToLastOccurrence: Boolean =
        pinnedRun >= lastOccurrence.toInstant() && pinnedRun < lateLimit.toInstant()
    return belongsToLastOccurrence && now < lateLimit
}
