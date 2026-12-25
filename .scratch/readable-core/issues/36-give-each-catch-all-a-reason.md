# 36: Failures: give each catch-all its reason

Status: needs-info
Device: none
Blocked by: 26, 30, 33
**Branch:** refactor/36-give-each-catch-all-a-reason

Missing: the owner's answer to "is a ViewModel action a boundary, where a catch-all is allowed?". `kotlin-style.md` §Failures names only a worker, the transport and startup; `UndoOfferViewModel.restore` (ticket 21) already does it with a reason. This ticket assumes yes. With no, it covers only the last two rows and the ViewModels get their own design.
Row 3: `.claude/rules/`. `SupabaseSessionInitializer` is auth (row 4), but only gains an annotation. No `try` or `catch` is rewritten. All 17 catches already rethrow or handle cancellation.

| Catch | Verdict |
| --- | --- |
| `CaptureViewModel.save` | Boundary. The expected failure, `DomainValidationException`, is already named before it |
| `EditFlashcardViewModel` load, save, delete; `FlashcardDetailViewModel` retry, delete; `NewDeckViewModel` load, create, update, delete | Boundary. Every cause shows the same message; naming some would crash the app on a database error |
| `StoreViewModel.install`, `StudyViewModel.loadSession`, `SuggestViewModel` add | Boundary, same reason |
| `SuggestViewModel.markSeen` | Boundary. It only logs: the user asked for nothing |
| `SettingsViewModel.linkGoogleAccount` | Boundary for now. No network is an expected failure and belongs in `AccountLinkResult`, but that changes the auth path |
| `SupabaseSessionInitializer.recoverFailedSession` | Boundary: transport. Any failed refresh means an expired session |
| `SuggestedWordsRefresher.attempt` | Boundary: a throw would end the loop that serves every later request |

## Acceptance
- [ ] Each function has `@Suppress("TooGenericExceptionCaught")` on itself, never on the class, and one line above it with its own reason.
- [ ] `rg 'TooGenericExceptionCaught' app/detekt-baseline.xml data/detekt-baseline.xml domain/detekt-baseline.xml` prints nothing: 11 entries leave, none is added.
- [ ] `git diff main -- '*.kt'` only adds lines, and no test changes.
- [ ] `kotlin-style.md` §Failures states the owner's answer and no longer announces a conversion it rules out.
- [ ] `scripts/check` green
