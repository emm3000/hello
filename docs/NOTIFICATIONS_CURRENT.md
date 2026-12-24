# Current Notifications

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | The study reminder and the daily words notification: channels, workers, schedule, permission, deep links |
| Source of Truth | No |
| Read this when | You touch `WorkManager` scheduling, a notification channel, `POST_NOTIFICATIONS` or a notification tap |
| Last verified | 2026-12-24 |

## Summary

The app posts two local notifications. The study reminder says how many cards are waiting. The daily words notification offers a new situation with words to learn. Each has its own channel, worker, settings and tap target. Nothing is pushed from a server.

| | Study reminder | Daily words |
|---|---|---|
| Channel id | `study_reminders` | `daily_words` |
| Notification id | `1001` | `1002` |
| Worker | `DueCardsReminderWorker` | `DailyWordsWorker` |
| Unique work name | `study_reminder_daily` | `daily_words_daily` |
| Default | On, 19:00 | On, 09:00, every day of the week |
| Tap opens | `Study`, all due cards | `Suggest` |

## Key files

- `app/src/main/kotlin/com/emm/hello/notifications/`: channels, workers, schedulers, the late-run rule and the permission port
- `app/src/main/kotlin/com/emm/hello/App.kt`: creates the channels and syncs both schedules
- `app/src/main/kotlin/com/emm/hello/navigation/LaunchDestination.kt`: the tap targets
- `app/src/main/kotlin/com/emm/hello/newfeatures/NewRoot.kt`: turns a tap target into navigation
- `domain/src/main/kotlin/com/emm/domain/reminder/`: study reminder settings and sync rule
- `domain/src/main/kotlin/com/emm/domain/dailywords/`: daily words settings, sync rule and weekday filter

## Channels

`App.onCreate()` creates both channels with default importance. Each worker also ensures its channel before posting. An existing channel is left as it is, so its name keeps the language it was created in.

## Schedule

Both schedulers delegate to `DailyWork`, which enqueues a 24-hour periodic work request with no constraints. `nextOccurrence(time, now)` in `StudyReminderSchedule.kt` finds the next time the clock shows the chosen time in the device zone. That instant goes to WorkManager through `setNextScheduleTimeOverride`.

The request uses `ExistingPeriodicWorkPolicy.UPDATE`, so pinning replaces the next run time. There are two syncs:

- **After a change to the switch, the time or the weekdays**, `SyncStudyReminderUseCase` and `SyncDailyWordsUseCase` always pin the next occurrence.
- **On every process start**, `App.onCreate()` calls `SyncStudyReminderOnStartUseCase` and `SyncDailyWordsOnStartUseCase`. They pin the next occurrence too, unless a late run is still pending. Then they leave the work untouched, so WorkManager can still run it.

All four cancel the work when the feature is off. The daily words ones also cancel when no weekday is selected.

`isLateRunPending` in `StudyReminderSchedule.kt` decides what a late run is. The run WorkManager has pinned must fall within the six hours after the last occurrence of the chosen time, and those six hours must not be over. After six hours the next occurrence is pinned instead, so yesterday's reminder does not arrive the next morning. The pinned time is read from `WorkInfo.nextScheduleTimeMillis`, without blocking the main thread.

After a run, WorkManager drops the override. The next run is due 24 hours after the last one finished, until a sync sets the time again.

## What a run does

**Study reminder**

1. Counts cards with `CountDueFlashcardsUseCase`: enriched, not deleted, and either never reviewed or due now.
2. If the count fails, returns `retry()`, which uses WorkManager's default exponential backoff.
3. If the count is zero, or the app's notifications are off, posts nothing.
4. Otherwise posts the count.

**Daily words**

1. Stops if the app's notifications or the `daily_words` channel are off. This comes first, so no AI credit is spent on a notification nobody can see.
2. Stops if the feature is off or today is not a selected weekday. The work itself runs every day.
3. Asks `PrepareDailyWordsUseCase` for a batch. An unseen batch is posted again without a backend call; see `SUGGEST_CURRENT.md`.
4. Posts the situation and the number of words, or nothing if there is no batch. It never retries, so an offline or failed day stays silent.

Debug builds use canned suggestions, so this notification never calls the backend there.

## Permission

Android 13 and later need `POST_NOTIFICATIONS`. The app asks for it in two places:

- "Start" on the welcome screen; see `ONBOARDING_CURRENT.md`
- turning on either switch in Settings; see `SETTINGS_CURRENT.md`

`SystemNotificationPermission` reads the app-wide notification switch, so a block made in system settings also counts as not granted. Without permission the work stays scheduled and posts nothing.

## Tapping a notification

The tap opens `MainActivity` with the extra `LaunchDestination.EXTRA_NAME`. `NewRoot` resets the back stack to `Today` plus the target, so back returns to `Today`.

- `MainActivity` reads the extra on a fresh start and in `onNewIntent`. A rotation does not navigate again.
- If the welcome screen has not been passed, the target is dropped and the welcome screen opens.
- The two `PendingIntent`s need different request codes (`0` and `1002`). Android ignores extras when it compares them, so a shared code would make one notification open the other's target.

## Settings

Both features store their settings in `SharedPreferences` through `data/src/main/kotlin/com/emm/data/remote/DataStore.kt`. The time is stored as an hour and a minute. The rows, the time picker and the last-weekday rule are in `SETTINGS_CURRENT.md`.

## Known limits

- A run that is six hours late or more is skipped, unless WorkManager starts it before the sync has pinned the next one. That can happen after a reboot, because WorkManager restarts overdue work on its own.
- If the process stays alive for days, the time drifts later, because each run is due 24 hours after the last one.
- A time zone change applies at the next sync, not at once. After a shift of less than six hours, a run still pinned to the old zone can count as late. It then runs once at the old zone's hour.
- The reminder counts every new card. `Study` limits new cards per day, so it can show fewer than the notification says.

## Verify on a device

The reliable test is to pick a time a few minutes ahead in Settings and wait. The study reminder needs at least one due card. Test twice: with the app in the background, and after killing its process with `adb shell "run-as com.emm.hello kill -9 <pid>"`. Do not use `am kill` or `am force-stop`: WorkManager treats both as a force stop and restarts the work on its own, which hides scheduling bugs. Leave 15 minutes between two runs of the same work, or turn the switch off and on.

- `adb shell dumpsys jobscheduler` lists the job under `com.emm.hello`.
- `adb shell am broadcast -a androidx.work.diagnostics.REQUEST_DIAGNOSTICS -p com.emm.hello` prints WorkManager's state to logcat.
- The exact run time is `WorkSpec.next_schedule_time_override` in `no_backup/androidx.work.workdb`. Copy it with `adb exec-out run-as com.emm.hello`, together with its `-wal` and `-shm` files. The main file alone can be out of date.
- Forcing the job with `cmd jobscheduler run -f` does not help before the scheduled time: WorkManager logs "executed before schedule" and waits.
