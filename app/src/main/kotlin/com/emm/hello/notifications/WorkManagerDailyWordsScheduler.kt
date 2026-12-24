package com.emm.hello.notifications

import android.content.Context
import com.emm.domain.dailywords.DailyWordsScheduler
import com.emm.domain.time.Clock
import java.time.LocalTime

private const val UNIQUE_WORK_NAME = "daily_words_daily"

class WorkManagerDailyWordsScheduler(
    context: Context,
    clock: Clock,
) : DailyWordsScheduler {

    private val dailyWork = DailyWork(context, clock, UNIQUE_WORK_NAME, DailyWordsWorker::class.java)

    override fun schedule(time: LocalTime) {
        dailyWork.schedule(time)
    }

    override fun scheduleKeepingLateRun(time: LocalTime) {
        dailyWork.scheduleKeepingLateRun(time)
    }

    override fun cancel() {
        dailyWork.cancel()
    }
}
