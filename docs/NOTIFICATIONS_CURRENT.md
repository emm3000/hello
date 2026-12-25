# Current Notifications

Last verified: 2026-12-24

## What it is for

The app has two daily notifications, each at a time the user chooses. The study reminder says how many cards are waiting, and opens Study for all decks. The daily words notification offers a new situation with words to learn, and opens Suggest. Both are on by default. The phone schedules them; nothing is pushed from a server (ADR 0019).

## Start here

- `DailyWork.kt`: how both are scheduled with WorkManager.
- `StudyReminderSchedule.kt`: the next time, and what a late run is.
- `DueCardsReminderWorker.kt` and `DailyWordsWorker.kt`: what each run does.

## Rules

### Schedule

- Each notification has its own periodic work, every 24 hours, with no conditions. The app pins the time of the next run; WorkManager then forgets that time after the run.
- **A change in Settings always pins the next time the clock shows the chosen hour.**
- **Every start of the process pins it too, unless a late run is still waiting.** Android can start the process only to do that run, so pinning the next one here would lose today's notification.
- A run is late when it was pinned for the last chosen time, or for less than six hours after it, and those six hours are not over. After six hours the next time is pinned instead, so yesterday's reminder does not arrive the next morning.
- Turning a notification off cancels its work. Daily words is also cancelled when no weekday is chosen, but Settings does not let the user remove the last one.
- The daily words work runs every day. The run itself checks that the notification is on and that today is a chosen weekday.

### What a run does

- **The study reminder** counts the cards Study could ask now. With none, it shows nothing.
- **Daily words checks first that the notification can be seen**: the app's notifications and its channel must be on. So no AI credit is spent on a notification nobody can see.
- If the last words were not seen yet, daily words shows the same ones again and does not call the backend (`SUGGEST_CURRENT.md`).
- Debug builds use words written in the app, so there this notification never calls the backend.

### Permission

- Android 13 and later need a permission. The app asks for it on "Start" in the welcome screen (`ONBOARDING_CURRENT.md`) and when the user turns on one of the two switches in Settings (`SETTINGS_CURRENT.md`).
- The app reads the general notification switch of the phone, so notifications blocked in the system settings also count as not allowed. The work stays scheduled and shows nothing.

### Tapping a notification

- The app opens on the target, and Back goes to Today. A rotation does not open it again.
- Before the welcome screen is passed, the target is dropped.
- The two `PendingIntent`s need different request codes. Android does not look at the extras when it compares them, so with the same code one notification would open the target of the other.

### Channels

- A channel that exists is never changed, so its name keeps the language it was created in.

## Failures

- **The cards cannot be counted**: the run is tried again later, with WorkManager's own waits.
- **The daily words cannot be prepared**, for example without a connection: nothing is shown that day, and it is not tried again.
- **The state of the work cannot be read when the app starts**: the schedule stays as it was.

## Limits

- After six hours a late run is normally skipped. WorkManager can still start it before the app pins the next one, for example after a reboot, because it restarts overdue work on its own.
- If the process stays alive for days, the time drifts later, because each run is due 24 hours after the last one finished.
- A change of time zone applies the next time the schedule is pinned. After a change of less than six hours, a run pinned for the old zone can count as late. It then runs once at the hour of the old zone.
- The reminder counts every new card. Study limits the new cards of a day, so it can show fewer than the notification says.
- The welcome flag is read once, when the process starts. So after "Start", a tap on a notification opens the app but not its target, until the process starts again.

## Not in the code

### Verify on a device

The reliable test is to pick a time a few minutes ahead in Settings and wait. The study reminder needs at least one due card. Test twice: with the app in the background, and after killing its process with `adb shell "run-as com.emm.hello kill -9 <pid>"`. Do not use `am kill` or `am force-stop`: WorkManager treats both as a force stop and restarts the work on its own, which hides scheduling bugs. Leave 15 minutes between two runs of the same work, or turn the switch off and on.

- `adb shell dumpsys jobscheduler` lists the job under `com.emm.hello`.
- `adb shell am broadcast -a androidx.work.diagnostics.REQUEST_DIAGNOSTICS -p com.emm.hello` prints WorkManager's state to logcat.
- The exact run time is `WorkSpec.next_schedule_time_override` in `no_backup/androidx.work.workdb`. Copy it with `adb exec-out run-as com.emm.hello`, together with its `-wal` and `-shm` files. The main file alone can be out of date.
- Forcing the job with `cmd jobscheduler run -f` does not help before the scheduled time: WorkManager logs "executed before schedule" and waits.
