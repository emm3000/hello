# 07: Notifications: a run that starts the process is skipped

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/07-notifications-cold-start

When Android starts the process to run a reminder, `App.onCreate()` syncs both schedules first. The chosen time has just passed, so `nextOccurrence` returns tomorrow and the `UPDATE` policy moves today's run. Both the study reminder and the daily words notification are affected.
Found by reading the code and WorkManager 2.12.0; not reproduced on a device. Load `mattpocock-skills:diagnosing-bugs` and reproduce it before changing anything.
Read `docs/NOTIFICATIONS_CURRENT.md` (Schedule, Known limits, Verify on a device), `app/src/main/kotlin/com/emm/hello/App.kt` and `app/src/main/kotlin/com/emm/hello/notifications/`.

## Acceptance
- [ ] The ticket records whether the bug reproduces: time set a few minutes ahead, app in the background, `adb shell am kill com.emm.hello`, wait
- [ ] Both notifications arrive on the day they are due after the process was killed
- [ ] Opening the app after the chosen time, but before a delayed run, does not skip that day
- [ ] Changing the time in Settings still moves the next run
- [ ] A run does not post twice on the same day
- [ ] A test fails on the old behavior and passes on the new one
- [ ] `docs/NOTIFICATIONS_CURRENT.md` no longer lists the fixed limits
- [ ] `scripts/check` green
