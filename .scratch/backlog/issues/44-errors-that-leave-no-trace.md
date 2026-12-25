# 44: Failures: errors that leave no trace

Status: ready-for-agent
Device: none
Blocked by: 36, 38
**Branch:** fix/44-errors-that-leave-no-trace

Ticket 36 and its review found three places where an error is dropped or a cancellation is swallowed. Found by reading, not run. The user loses no data in any of them. Row 3: `startup/`. Read `.claude/rules/kotlin-style.md` §Failures.

- `SettingsViewModel.requestGoogleSignIn` shows "Couldn't link your Google account" and drops the error inside `GoogleSignInResult.Failure`, so a wrong client id and a missing activity look the same.
- `PrepareDailyWordsUseCase.fetchNewBatch` turns a database error into "no words today". `:domain` cannot use the Android log, so the error has to reach `DailyWordsWorker` or a telemetry interface.
- `AppStartupCoordinator` wraps suspending calls in `runCatching`, which swallows cancellation.

## Acceptance
- [ ] The Google error is logged with its cause; what the user sees does not change.
- [ ] A database error while preparing the daily words is logged or reported once. No notification that day stays the result, and an offline day is not reported as an error.
- [ ] Startup rethrows cancellation, and one failed step still does not stop the next ones, with a test for each.
- [ ] `kotlin-style.md` §Failures says when a use case may hold a catch-all, true of the three in `:domain` (`PrepareDailyWordsUseCase`, `SuggestedWordsRefresher`, `EnrichCapturedFlashcardUseCase`); one it does not allow moves to its boundary.
- [ ] No log or report carries the user's words, tokens or email.
- [ ] `scripts/check` green
