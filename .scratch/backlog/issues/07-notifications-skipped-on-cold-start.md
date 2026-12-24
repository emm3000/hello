# 07: Notifications: a run that starts the process is skipped

Status: done
Device: emulator
Blocked by: None
**Branch:** fix/07-notifications-cold-start

When Android starts the process to run a reminder, `App.onCreate()` syncs both schedules first. The chosen time has just passed, so `nextOccurrence` returns tomorrow and the `UPDATE` policy moves today's run. Both the study reminder and the daily words notification are affected.
Found by reading the code and WorkManager 2.12.0; not reproduced on a device. Load `mattpocock-skills:diagnosing-bugs` and reproduce it before changing anything.
Read `docs/NOTIFICATIONS_CURRENT.md` (Schedule, Known limits, Verify on a device), `app/src/main/kotlin/com/emm/hello/App.kt` and `app/src/main/kotlin/com/emm/hello/notifications/`.

## Acceptance
- [x] The ticket records whether the bug reproduces: time set a few minutes ahead, app in the background, `adb shell am kill com.emm.hello`, wait
- [x] Both notifications arrive on the day they are due after the process was killed
- [x] Opening the app after the chosen time, but before a delayed run, does not skip that day
- [x] Changing the time in Settings still moves the next run
- [x] A run does not post twice on the same day
- [x] A test fails on the old behavior and passes on the new one
- [x] `docs/NOTIFICATIONS_CURRENT.md` no longer lists the fixed limits
- [x] `scripts/check` green

## Comments

- **Reproduced on `hello-1`, 2026-12-24.** Target 15:22, process killed with a signal, as Android does to free memory. The job started the process at 15:22:17, the start-up sync moved both runs to the next day, and WorkManager stopped the job before either worker ran.
- **Fixed.** With the same steps both notifications arrive. They also arrive when the app is opened just after the chosen time. Reopening it later that day posts nothing more and pins the next day. Changing the time in Settings moves the run.
- **Testing traps.** `am kill` hides the bug, because WorkManager treats it as a force stop and restarts the work itself. Two runs of the same work need 15 minutes between them, so cancel the work before repeating a test.
- **Not reproduced, same as before the fix:** if the process starts just before the chosen time, the worker can run before the update lands, and WorkManager could post a second time 15 minutes later.
- Reading order: `StudyReminderSchedule.kt` (the rule), `DailyWork.kt` (the shared WorkManager code), `App.kt`, the two `Sync...OnStartUseCase.kt`, `StudyReminderScheduleTest.kt`.
