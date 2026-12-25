# 52: Suggest: a long saved text stops every suggestion

Status: done
Device: emulator
Blocked by: None
**Branch:** fix/52-long-saved-text-stops-suggest

Found in ticket 48. The app sends the last 20 saved words to `suggest-words`, and the server refuses the whole request when one has more than 64 characters (`recent_words` in `supabase/functions/_shared/schema.ts`). Someone who saves a sentence gets no suggestions until 20 newer words push it out. Read in the code, not run.
The app is where it is corrected, so no deploy is needed: a text over the limit says little about the level of the user, so it is left out of the request.
Row 2.

## Acceptance
- [x] The first comment proves the defect: a test shows the request the app sends today and the server schema refusing it
- [x] A saved text over the limit is left out, and the shorter ones are still sent
- [x] The other lists of the request (`excluded_situations`, `excluded_words`) are checked against the server limits in length and count; the comments say what each can reach, and any that can go over is corrected too
- [x] Words saved in Suggest before one of them fails are enriched at once, not at the next launch
- [x] The error screen does not blame the connection when the credits ran out; the copy is in both locales
- [x] No file under `supabase/` changes; `docs/SUGGEST_CURRENT.md` matches; `scripts/check` green

## Comments

**The defect, on the code before the fix.** A temporary test ran the real `RefreshSuggestedWordsUseCase` and `RemoteWordSuggestionRepository` with three saved texts, one of them a sentence of 71 characters, and wrote the body that reached the transport. The same test did it through `PrepareDailyWordsUseCase`. A Deno script then gave both bodies to `suggestWordsRequestSchema`. The test and the script were removed.

- Body, the same on both paths: `{"recent_words":["borrow","I would like to know whether the store is still open on Sunday mornings","receipt"],"excluded_situations":["At a cafe"],"excluded_words":["order"]}`
- Screen and daily words: `REFUSED [{"origin":"string","code":"too_big","maximum":64,"inclusive":true,"path":["recent_words",1],...}]`

The daily words were hit without a trace for the user: `PrepareDailyWordsUseCase` turns the error into no notification.

**What each list can reach, against the server limits**

| List | Server: count, length | What the app could send before | Now |
|---|---|---|---|
| `recent_words` | 50, 1 to 64 | 20 texts of any length, because a card has no maximum length | refused texts are left out |
| `excluded_situations` | 30, 1 to 200 | 30 texts of any length: the server puts no maximum on the situation it returns, and the history stores it whole | the same |
| `excluded_words` | 120, 1 to 120 | 120 texts of any length, for the same reason | the same |

- No count could go over. Lengths could in all three, so all three are corrected. Only the length of `recent_words` needs nothing but the user; the other two need the AI to answer with a very long text.
- Texts are left out before the count is applied, so a refused one does not take the place of an accepted one in the two excluded lists. The 20 most recent cards are read first, so a long one there is not replaced by an older card.
- The empty text is covered too, because the server also refuses it.
- Kotlin counts UTF-16 units and zod counts code points, so the app is only stricter: the server accepts 64 emoji, which are 128 units, and the app leaves them out.
- A Deno script confirmed the six numbers: a body with the six at the limit is accepted, and each one raised by 1 is refused.

**Red runs before the fix**
- `invoke leaves out the saved texts the server refuses and still sends the others`: `expected:<[borrow, aaa... (64), receipt]> but was:<[borrow, bbb... (65), , aaa... (64), receipt]>`
- `invoke leaves out the past situations over 200 characters and the past words over 120`: `expected:<[sss... (200)]> but was:<[sss... (201), sss... (200)]>`. It stopped there, so the assertion on the words was seen red apart, with the limit of that list raised to 121 on purpose and then restored: `expected:<[www... (120)]> but was:<[www... (121), www... (120)]>`
- `the request for the daily words leaves out a saved text over 64 characters`: `expected:<[borrow, receipt]> but was:<[borrow, bbb... (65), receipt]>`
- `the words saved before one fails are enriched and the user is asked to try again`: `expected: EnqueueEnrichment(flashcardIds=[card-a])`, `but was : ShowMessage(messageRes=2131821101, formatArg=null)`
- `a request refused for lack of credits reports when they come back`: `expected:<CreditsExhausted(resetAt=2026-11-03T00:00:00Z)> but was:<Failed(error=...GenerationCreditsExhaustedException: Generation credits exhausted)>`
- `a request refused for lack of credits says when the credits come back`: `expected: CreditsExhausted(resetAt=2026-09-11T00:00:00Z)`, `but was : Technical`

**Emulator `emulator-5624`, on `4024356d`**
- Six words added in Suggest: six cards saved, and six `FlashcardEnrichmentWorker` started at once.
- The error screens need a failing server, which a debug build does not have. They were taken with two temporary builds in which `CannedWordSuggestionRepository` threw `GenerationCreditsExhaustedException`, with a reset at midnight UTC, or `IOException`. Those changes were never committed, and the emulator has the clean build again.
- The emulator is on Lima time, and the screen shows 19:00.
- Card Detail takes its credits text from the same shared function now. Its text did not change, and it was not opened on the device.
- A word that fails to save was not reproduced on the device; the test covers it.
- The emulator keeps the cards added in this check.

**Evidence** (`.f1.png` to `.f5.png` and `.xml` for each)
- `/Users/emm/AndroidStudioProjects/Hello-suggest/.evidence/52-selected-4024356d.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-suggest/.evidence/52-no-credits-en-4024356d.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-suggest/.evidence/52-no-credits-es-4024356d.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-suggest/.evidence/52-error-en-4024356d.f1.png`

**Seen, not changed**
- Every other failure still says "Check your connection", also when the server is the one that failed. It is in the Limits of the doc.
- "Try again" stays on the screen without credits. A refused request costs nothing, and it works again after the reset.
- After "menu" was enriched, the canned AI had renamed the card to "Can I see the menu?", so Suggest offered "menu" again.

**Reading order**
1. `domain/src/main/kotlin/com/emm/domain/suggestion/WordSuggestionRequest.kt`: the six server limits, and the request built within them.
2. `domain/src/main/kotlin/com/emm/domain/suggestion/RefreshSuggestedWordsUseCase.kt`: the only place that builds the request, for the screen and for the daily words.
3. `domain/src/test/kotlin/com/emm/domain/suggestion/RefreshSuggestedWordsUseCaseTest.kt` and `PrepareDailyWordsUseCaseTest.kt`: what is left out on each path.
4. `app/src/main/kotlin/com/emm/hello/newfeatures/suggest/SuggestViewModel.kt`: `addSelectedWords` enriches what was saved, and `toLoadFailure` says which failure the screen shows.
5. `domain/src/main/kotlin/com/emm/domain/suggestion/SuggestionRefreshStatus.kt` and `SuggestedWordsRefresher.kt`: running out of credits is an outcome of its own.
6. `app/src/main/kotlin/com/emm/hello/newfeatures/suggest/SuggestLoadFailure.kt`, `SuggestUiState.kt`, `SuggestScreen.kt` and `SuggestScreenPreview.kt`: one value says which failure it is, and the screen shows its text.
7. `app/src/main/kotlin/com/emm/hello/newfeatures/shared/CreditsAvailableMessage.kt` and `newfeatures/card/EnrichmentNotice.kt`: the hour the credits come back, moved out of Card Detail to be shared.
8. `app/src/main/res/values/strings.xml` and `values-es/strings.xml`: that text has a name that is not of Card Detail.
9. `domain/src/test/kotlin/com/emm/domain/suggestion/SuggestedWordsRefresherTest.kt` and `app/src/test/java/com/emm/hello/newfeatures/suggest/SuggestViewModelTest.kt`: the new cases.
10. `docs/SUGGEST_CURRENT.md`: the new behavior and what is still a limit.
