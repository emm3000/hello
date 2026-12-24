package com.emm.hello.notifications

import android.content.Context
import com.emm.domain.reminder.StudyReminderScheduler
import com.emm.domain.time.Clock
import java.time.LocalTime

private const val UNIQUE_WORK_NAME = "study_reminder_daily"

class WorkManagerStudyReminderScheduler(
    context: Context,
    clock: Clock,
) : StudyReminderScheduler {

    private val dailyWork = DailyWork(context, clock, UNIQUE_WORK_NAME, DueCardsReminderWorker::class.java)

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
