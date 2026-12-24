package com.emm.hello.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.emm.domain.time.Clock
import com.emm.hello.logging.logError
import com.google.common.util.concurrent.ListenableFuture
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private const val REPEAT_INTERVAL_HOURS = 24L
private const val TAG = "DailyWork"

internal class DailyWork(
    private val context: Context,
    private val clock: Clock,
    private val uniqueName: String,
    private val workerClass: Class<out ListenableWorker>,
) {

    fun schedule(time: LocalTime) {
        pinToNextOccurrence(time, currentTime())
    }

    fun scheduleKeepingLateRun(time: LocalTime) {
        val workInfos: ListenableFuture<List<WorkInfo>> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWork(uniqueName)
        workInfos.addListener({ pinUnlessLate(time, workInfos) }, Runnable::run)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName)
    }

    private fun pinUnlessLate(time: LocalTime, workInfos: ListenableFuture<List<WorkInfo>>) {
        val existingWork: List<WorkInfo> = runCatching { workInfos.get() }.getOrElse { error ->
            logError(TAG, "$uniqueName:read failed ${error.message}", error)
            return
        }
        val pinnedRun: Instant? = existingWork.firstOrNull()?.nextScheduleTimeMillis?.let(Instant::ofEpochMilli)
        val now: ZonedDateTime = currentTime()
        if (isLateRunPending(time, now, pinnedRun)) return
        pinToNextOccurrence(time, now)
    }

    private fun pinToNextOccurrence(time: LocalTime, now: ZonedDateTime) {
        val nextRun: ZonedDateTime = nextOccurrence(time, now)
        val request: PeriodicWorkRequest =
            PeriodicWorkRequest.Builder(workerClass, REPEAT_INTERVAL_HOURS, TimeUnit.HOURS)
                .setNextScheduleTimeOverride(nextRun.toInstant().toEpochMilli())
                .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            uniqueName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    private fun currentTime(): ZonedDateTime = clock.now().atZone(ZoneId.systemDefault())
}
