# 36: Failures: give each catch-all its reason

Status: done
Device: none
Blocked by: 26, 30, 33
**Branch:** refactor/36-give-each-catch-all-a-reason

Decided by the owner on 2026-12-24: a ViewModel action is a boundary, where a catch-all is allowed when it shows the user a message and its reason is written on the function. Without it, an error nobody foresaw would close the app. `kotlin-style.md` §Failures names only a worker, the transport and startup today; `UndoOfferViewModel.restore` (ticket 21) already does it with a reason.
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
| Added in review: `PrepareDailyWordsUseCase.fetchNewBatch`, `FlashcardEnrichmentWorker.enrich` | Boundary: a worker |
| Added in review: `RemoteFlashcardGenerationRepository` and `RemoteWordSuggestionRepository`, `send` and `read`; `FirebaseAppCheckTokenProvider.token` | Boundary: transport |
| Added in review: `GoogleCredentialClient.signIn` | Boundary: Google sign-in. Cancelling and having no account are named before it |

## Acceptance
- [x] Each function has `@Suppress("TooGenericExceptionCaught")` on itself, never on the class, and one line above it with its own reason.
- [x] `rg 'TooGenericExceptionCaught' app/detekt-baseline.xml data/detekt-baseline.xml domain/detekt-baseline.xml` prints nothing: 11 entries leave, none is added.
- [x] `git diff main -- '*.kt'` changes only comments and `@Suppress` lines: it adds them, and replaces the one old comment on `UndoOfferViewModel.restore`. No test changes.
- [x] `kotlin-style.md` §Failures states the owner's answer and no longer announces a conversion it rules out.
- [x] `scripts/check` green

## Comments

Each of the 17 functions now carries its own reason and its own `@Suppress`. The review widened the scope to 8 older functions that had the `@Suppress` with no reason, and to `UndoOfferViewModel.restore`, whose reason was incomplete. No `try`, `catch` or test changed, so the app behaves as before.

The verdict table was checked against the code after tickets 30, 33 and 35. Every row holds: 16 catches rethrow `CancellationException`, and `SuggestedWordsRefresher.attempt` handles it with `ensureActive()`. `StudyViewModel.loadSession` shows its error screen with a Retry button instead of a short message.

One line outside §Failures changed too: §Limits in `kotlin-style.md` warned that detekt stays silent when a listed class gains another catch-all. No class is listed any more, so detekt now reports it.

### Evidence

- `rg 'TooGenericExceptionCaught'` on the three detekt baselines prints nothing. 11 entries left: 9 in `app`, 1 in `data`, 1 in `domain`.
- `git diff --numstat main -- '*.kt'` shows 43 lines added and 1 removed, in 17 production files. The removed line is the old comment on `UndoOfferViewModel.restore`, rewritten at the reviewer's request. No test file is in the diff.
- `scripts/check` green, with detekt and the unit tests of the three modules.

### Found while writing the reasons, not changed

The first two are ticket 44.

- `GoogleSignInResult.Failure` carries the error, but `SettingsViewModel.requestGoogleSignIn` drops it: the user sees a message and nothing is logged.
- `PrepareDailyWordsUseCase.fetchNewBatch` drops the error. A failed call to the AI is recorded by the transport, but a database error leaves no trace.
- The Store shows a deck as installed after an install that stopped halfway. That is ticket 43.

All 8 older functions handle cancellation. The two `read` functions do not suspend, so they have none to rethrow.

### Reading order

1. `.claude/rules/kotlin-style.md`: the rule, in §Failures.
2. `NewDeckViewModel.kt`: load, create, update and delete a deck.
3. `EditFlashcardViewModel.kt`: load, save and delete a card from its form.
4. `FlashcardDetailViewModel.kt`: try the AI again, or delete the card.
5. `CaptureViewModel.kt`: save a new word.
6. `SuggestViewModel.kt`: add the chosen words, and mark the batch as seen, which only logs.
7. `StoreViewModel.kt`: install a ready-made deck.
8. `StudyViewModel.kt`: load the study session.
9. `SettingsViewModel.kt`: link the Google account.
10. `SupabaseSessionInitializer.kt`: renew a session that failed.
11. `SuggestedWordsRefresher.kt`: answer one request for new words.
12. `UndoOfferViewModel.kt`: bring back a deleted card or deck.
13. `PrepareDailyWordsUseCase.kt` and `FlashcardEnrichmentWorker.kt`: work that runs in the background.
14. `RemoteFlashcardGenerationRepository.kt` and `RemoteWordSuggestionRepository.kt`: call the AI and read its answer.
15. `FirebaseAppCheckTokenProvider.kt` and `GoogleCredentialClient.kt`: Firebase and Google sign-in.
16. The three `detekt-baseline.xml` files: only deletions.
