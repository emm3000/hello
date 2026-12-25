# 53: Startup: the welcome screen can show again, and a notification can lose its target

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/53-welcome-shown-again

Found in ticket 49 by reading, not run. `AppStartupCoordinator` reads the welcome flag once per process. In the process where the user taps "Start" it stays `false`. If the activity is closed and opened again in that process, the welcome screen shows again, and a tap on a notification loses its target. Leaving with Home does not cause it.
Row 3: `startup/`. Ticket 44 changes the same file, so they do not share a wave.

## Acceptance
- [ ] After "Start", a new activity in the same process opens the app, not the welcome screen
- [ ] After "Start", a notification tapped in the same process opens its target
- [ ] A test for each that failed before the fix; the comments quote it
- [ ] Both exercised on `hello-1` without wiping the app; if no first launch is possible, say it was not run
- [ ] The limit leaves `docs/ONBOARDING_CURRENT.md` and `docs/NOTIFICATIONS_CURRENT.md`; `scripts/check` green
