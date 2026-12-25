# 48: Docs: shorten Suggest, Settings, Study and Today

Status: done
Device: none
Blocked by: 47
**Branch:** docs/48-short-docs-study-side

Apply the rule of ticket 47 in `docs/README.md` to `SUGGEST_CURRENT.md`, `SETTINGS_CURRENT.md`, `STUDY_CURRENT.md` and `TODAY_CURRENT.md`, 865 lines together. `CAPTURE_CURRENT.md` is the example to follow. Row 3: a judgment per line.

## Acceptance
- [x] One commit per doc. The target is 40 to 80 lines each; a rule is never dropped to reach it.
- [x] The comments have, per doc, the same table as ticket 47: every rule, failure case and limit of the old doc and where it is now.
- [x] A decision with a rejected alternative becomes an ADR with the next free number; the second branch to land renumbers its own.
- [x] A statement the code contradicts is not carried over; the comments list it.
- [x] No link to a heading that no longer exists; `scripts/check` green

## Comments

The four docs went from 865 lines to about 230. Three decisions left them for ADRs 0013, 0014 and 0015.

"Doc" is the new version of the same doc, with its section. A test is named when it holds the rule. Rows marked `file` left the doc because one file shows them.

### Today: where each rule, failure case and limit is now

`Stats` is `GetDashboardStatsUseCaseTest`, `UiState` is `TodayUiStateTest`, `VMTest` is `TodayViewModelTest`.

| Old doc said | Now |
|---|---|
| Start destination; one question, one tap | Doc, What it is for |
| No list, search or filter; Library and Settings have them | Doc, What it is for |
| The count is due reviews plus the new cards still allowed | Doc, The count; ADR 0013; `Stats`: `cards due today counts every due review plus the whole untouched daily allowance` |
| It matches the session | Doc, The count, with the exception of a change in between |
| Held back cards and the count come from one budget | file: `GetDashboardStatsUseCase.kt`, `countDueToday`; `Stats`: `a spent allowance holds back every new card that exists` |
| Local calendar day | Doc, The count; `Stats`: `the daily allowance is measured over the local calendar day` |
| Start opens all decks, because the count covers all | Doc, The count; `VMTest`: `StudyClicked always targets the all-due-decks session` |
| "Study N more": N is what is held back, 10 at most | Doc, With nothing due; `UiState`: the `more new cards ...` cases |
| It is the only way on when the limit is used up | ADR 0013 |
| The extra travels in the route | Doc, With nothing due; `VMTest`: `StudyMoreClicked targets the all-due-decks session with one extra batch` |
| `nextDue` only when nothing is due; its count is of that day | Doc, With nothing due; `Stats`: `invoke counts the next batch only over the day it falls on` |
| New cards waiting win over the next review; the text shows the number of the button | Doc, With nothing due |
| Texts for later today, tomorrow, in D days | file: `TodayCardStack.kt` |
| An empty library has no state of its own | Doc, Limits |
| Estimate: 15 s a card, rounded up, 1 minute at least | file: `TodayUiState.kt`; `VMTest`: `estimated session minutes round up and never fall below one` |
| Ring: studied out of studied plus due | Doc, Ring and day; `UiState`: the `ring ...` cases |
| Day number: the streak, plus one before studying | Doc, Ring and day; `UiState`: the `day number ...` cases |
| Nothing shows in the stack or the actions while loading | file: `TodayCardStack.kt`, `TodayActions.kt` |
| Only one button carries the accent | Doc, With nothing due; `.claude/rules/ui-components.md` |
| The count is never the button; no big metric | Doc, Ring and day; `DESIGN_BRIEF.md` §Today |
| Other screens open without the ViewModel | file: `TodayRoute.kt` |
| Read only | file: `TodayViewModel.kt` |

Added, because the code does it and no doc said it: a failed read closes the app, and the numbers do not change while the screen stays open.

### Study: where each rule, failure case and limit is now

`Session` is `GetStudySessionUseCaseTest`, `VMTest` is `StudyViewModelTest`, `Schedule` is `ScheduleFlashcardReviewUseCaseTest`, `Item` is `StudySessionItemTest`.

| Old doc said | Now |
|---|---|
| One card, one item, one grade; the AI's study cards are ignored | Doc, Which cards; ADR 0004; `Item`: `flashcard with several active study cards maps to exactly one item` |
| Reviews first, new cards last, shuffled in each group | Doc, Which cards; `Session`: `due reviews always come before never-reviewed cards` |
| 10, 20 or 30 new cards a day, read on each load | Doc, Which cards; ADR 0013; `Session`: `session admits new cards up to the stored daily limit` |
| Reviews are never held back | Doc, Which cards; `Session`: `due reviews are never held back by a spent allowance` |
| Introduced today: the first review falls today | Doc, Which cards; `DefaultStudyStatsRepositoryTest`: the `countCardsFirstReviewedIn ...` cases |
| The same budget drives Today | `TODAY_CURRENT.md`, The count |
| The extra is exact, whatever was studied today | Doc, Which cards; `NewCardBudgetTest`: the `extending ...` cases |
| Without an extra, the stored limit applies | file: `GetStudySessionUseCase.kt`, `budgetFor` |
| "Study N more" can be used again and resets the tallies | Doc, Which cards; `VMTest`: `study more clicked resets the tallies of the finished session` |
| The label uses the held back number, not 10 | Doc, Which cards; `VMTest`: `a load that held a single card back offers exactly that card` |
| A session opened with an extra keeps it on Retry | Doc, Failures; `VMTest`: `retry after a failure keeps the extra batch the route asked for` |
| `ALL_DUE_DECKS` stands for every deck | file: `StudyRoute.kt` |
| Graduation: review state and 21 days of stability | Doc, Which side is asked; `Schedule`: `invoke stamps productionSince with clock now when a REVIEW card crosses stability 21` |
| Never cleared | Doc, Which side is asked; ADR 0002; `Schedule`: `invoke keeps productionSince when AGAIN moves a graduated card to RELEARNING` |
| `cue`: the translation, or the meaning | Doc, Which side is asked; `Item`: the two `cue ...` cases |
| The speaker only when the word is visible | Doc, Which side is asked; `Item`: `PRODUCTION direction reveals the word only on the back face` |
| Speech stops when the word hides | Doc, Which side is asked, narrowed to when no English word is visible; the other case is in Limits |
| One id for the speech of the word | file: `StudyScreen.kt`, `WORD_UTTERANCE_ID` |
| The speaker is disabled until the engine is ready | Doc, Failures (no voice); file: `StudyScreen.kt` |
| Each grade is saved at once, as given | Doc, Grading; `VMTest`: `each review is persisted immediately with the grade as given` |
| `AGAIN` counts as forgot, the rest as knew | file: `StudyViewModel.kt`, `tallied`; `VMTest`: `again counts as forgot and every other grade counts as knew` |
| Forgot, Knew it, long press for `EASY`; `HARD` has no button | Doc, Grading and Limits |
| Neutral colors; no swipe | Doc, Grading; ADR 0003 |
| No Start stage, no exit confirmation | Doc, Grading; ADR 0014; `VMTest`: `exit clicked mid-session emits navigate back without asking for confirmation` |
| No typed answer | ADR 0004 |
| The session ends after the last grade; an empty one never ends | Doc, Grading; `VMTest`: `session finished is set only after the last card is graded`, `empty session shows the empty state instead of finishing` |
| A failed load is not an empty session | Doc, Failures; `VMTest`: `failed load sets error and clears isLoading without showing empty` |
| Order of the stages | file: `StudyStage.kt`; `StudyStageTest` |
| The face returns to the front with each card | file: `StudyScreen.kt` |
| A tap on the card turns it, both ways | file: `StudyScreen.kt` |
| Contents of the two faces | file: `StudyCard.kt` |
| The end screen and its three numbers | file: `StudyCanvas.kt` |
| The end of the session is state, not an effect | file: `StudyUiState.kt` |
| Usage pattern and irregular forms are not shown | Doc, Limits |
| The meaning shows twice without a translation | Doc, Limits |
| Position, progress and card hue | file: `StudyScreen.kt`, `StudyTop.kt` |
| The buttons of each stage | file: `StudyActionDock.kt` |

Added: `HARD` must stay in `ReviewGrade` (`toFsrsRating` is the position, and commit `d93a1dcd` says so), the failure of a save, and the limits on a second tap, on Retry after "Study N more", and on a session of one deck.

### Suggest: where each rule, failure case and limit is now

`Refresher` is `SuggestedWordsRefresherTest`, `Refresh` is `RefreshSuggestedWordsUseCaseTest`, `Prepare` is `PrepareDailyWordsUseCaseTest`, `VMTest` is `SuggestViewModelTest`.

| Old doc said | Now |
|---|---|
| 3 words and 3 phrases for one situation | Doc, What is asked for |
| Seeded from the user's recent words, the last 20 | Doc, What is asked for; `Refresh`: `invoke asks the suggestion repository for the recent words` |
| Three ways in | Doc, What it is for |
| The notification opens over Today | `NOTIFICATIONS_CURRENT.md` §Tapping a notification |
| One stored batch; going back in makes no call | Doc, When the AI is asked; ADR 0015; `Refresher`: `ensure does not call the backend when the pool already has words` |
| Requests are serialized, and the ones waiting are discarded | Doc, When the AI is asked; `Refresher`: `two refresh calls before advancing make exactly one backend call` |
| Offline makes no call | Doc, When the AI is asked; `Refresher`: `refresh while offline reports offline and does not call the backend` |
| Loading, offline and error appear only without words | Doc, Failures; `VMTest`: `a backend failure with a cached pool leaves loadFailed false` |
| History older than 60 days is deleted | Doc, What is asked for; `Refresh`: `invoke deletes history shown more than 60 days ago and keeps newer history` |
| 30 situations and 120 items are excluded | Doc, What is asked for; `Refresh`: `invoke excludes the most recent distinct history capped at 30 situations and 120 words` |
| What the filter drops, against every card | Doc, What is asked for; `SuggestedWordFilterTest` |
| Words that became cards leave the stored batch | Doc, What is asked for; `ObserveSuggestedWordsUseCaseTest`: `invoke removes already captured words from the cached batch` |
| The history filter runs only on a new reply, never on the stored batch | Doc, What is asked for; file: `ObserveSuggestedWordsUseCase.kt`, which passes no history |
| A new batch starts as not seen | file: `Suggestion.sq`, `insertBatch` |
| History is written with the batch, not when it is seen | Doc, What is asked for; `DefaultWordSuggestionCacheTest`: `a failing history write rolls back the batch it was stored with` |
| Seen once, only with words on screen | Doc, When the AI is asked; `VMTest`: the `... never sets the first seen time` cases |
| An unseen batch is reused by the notification | Doc, When the AI is asked; `Prepare`: `an unseen batch with usable items is returned without calling the repository` |
| When the notification gets no batch | `NOTIFICATIONS_CURRENT.md` §What a run does; `Prepare`: the cases that return null |
| The refused selection past the credits | Doc, Adding words; `VMTest`: `a third word beyond two remaining credits is refused and announced` |
| A selected word can be taken out at the limit | file: `SuggestViewModel.kt`, `toggleWord`; `VMTest`: `deselecting still works once the daily cap is reached` |
| Add does nothing while it runs or with no selection | file: `SuggestUiState.kt`, `canAdd` |
| An unknown balance limits nothing | Doc, Adding words; `VMTest`: `unknown credits never cap the selection` |
| When the balance shows | Doc, Adding words; `VMTest`: the two `the credits notice ...` cases |
| The target deck is the one of Capture | Doc, Adding words; `CAPTURE_CURRENT.md` §Which deck |
| Saved `PENDING` with the translation, then enriched | Doc, Adding words; `VMTest`: `add selected captures each word with its translation and emits enqueue then message then navigate back` |
| A duplicate is skipped; all duplicates stay on screen | Doc, Adding words; `VMTest`: `a duplicate word is skipped but the others are still added`, `add selected with every word already in the deck shows the all-known message and stays` |
| No deck | Doc, Failures; `VMTest`: `add selected with no deck shows the no-deck message and does not capture` |
| Any other error | Doc, Failures; `VMTest`: `a failure loading the decks releases the button and shows the add error` |
| Empty state | Doc, Failures; `VMTest`: `a refresh that yields no usable words ends with the empty state and no spinner` |
| A failed call is recorded and thrown, with no retry | Doc, Failures (no retry); file: `RemoteWordSuggestionRepository.kt` |
| A blank situation or no words is an error | file: `WordSuggestionResponse.kt`; `WordSuggestionResponseParserTest` |
| Debug uses canned batches, with a suffix when all are used | Doc, Debug builds, with the case where the result is empty; `CannedWordSuggestionRepositoryTest` |
| Server limits of the request | Doc, What is asked for and Limits; `AI_BACKEND_CURRENT.md` §API contract |
| The two exclusion lists are optional, and an empty one adds nothing to the prompt | file: `schema.ts`, `prompt.ts` |
| Phrases come back in the same `word` field | file: `prompt.ts` |
| A list over its limit is refused before a credit is taken | `AI_BACKEND_CURRENT.md` §Request flow |
| App Check and the session | `AI_BACKEND_CURRENT.md` §Session and App Check |
| No choice of situation, no edit of a word | Doc, Limits |
| Layout, texts, states and buttons | file: `SuggestScreen.kt` |

### Settings: where each rule, failure case and limit is now

`VMTest` is `SettingsViewModelTest`, `Import` is `ImportBackupDataSourceTest`, `RoundTrip` is `ExportImportIntegrationTest`.

| Old doc said | Now |
|---|---|
| What the screen offers | Doc, What it is for |
| Order and look of the sections | file: `SettingsScreen.kt`, and one file per section |
| The file pickers; closing one sends nothing | file: `SettingsRoute.kt` |
| Restoring asks for confirmation | Doc, Backup; `VMTest`: `ImportUriReceived shows confirmation dialog and stores uri`, `cancelImport dismisses dialog without importing` |
| Another version has its own message; the raw error is never shown | Doc, Failures; `SettingsOutcomeMessagesTest`: the two schema cases |
| Export and restore messages | Doc, Failures; `VMTest`: the export and import cases |
| New cards per day: 10, 20 or 30, 10 at first | Doc, New cards per day; `VMTest`: `DailyNewCardLimitSelected persists and updates state` |
| A stored number that is not an option reads as 10 | file: `DataStoreDailyNewCardLimitRepository.kt` |
| It applies without a restart | Doc, New cards per day |
| Turning on needs the permission; nothing is saved without it | Doc, Notifications; `VMTest`: the two `... without ... permission ...` cases |
| Android's answer is ignored and the permission is read | Doc, Notifications |
| Below Android 13 there is no prompt | Doc, Notifications |
| Only the switch that asked is turned on | Doc, Notifications; `VMTest`: `a granted permission after the daily words request enables daily words only`, `a granted permission after the reminder request leaves daily words untouched` |
| Denied: the switch stays off and the row says blocked | Doc, Notifications; `VMTest`: `a denied permission after the request keeps the reminder off and sets the blocked flag` |
| Changing a time or a day does not look at the permission | file: `SettingsViewModel.kt` |
| What a tap on each row does, apart from its switch | file: `RemindersSection.kt`, `DailyWordsSection.kt` |
| Closing the time picker saves nothing | file: `SettingsViewModel.kt`; `VMTest`: `dismissing the daily words time picker hides it without persisting` |
| The settings are read before the screen shows | file: `SettingsViewModel.kt`, `init` |
| Turning off never asks | Doc, Notifications; `VMTest`: `disabling the reminder never asks for the permission` |
| On and blocked at once; the saved switch does not change | Doc, Notifications; `VMTest`: `opening settings with an enabled but blocked reminder shows the blocked flag` |
| The blocked row opens the system settings; read again on return | Doc, Notifications; `VMTest`: `refreshing after granting permission in system settings clears the blocked flag` |
| A change always moves the schedule; a start keeps a late run | Doc, Notifications (the change); `NOTIFICATIONS_CURRENT.md` §Schedule |
| The last day cannot be removed | Doc, Notifications; `VMTest`: `the last selected weekday cannot be deselected` |
| Time and days are disabled while daily words are off | Doc, Notifications |
| Wheels, steps of 5 minutes, rounding | Doc, Limits (the steps); `WheelTimeTest` |
| Default times; how a time is stored | `NOTIFICATIONS_CURRENT.md`, Summary and §Settings |
| Linking keeps the user; the fallback signs in | Doc, Google account; ADR 0006; `SupabaseAccountRepositoryTest`: `linking a Google identity that belongs to another user signs in to that user instead` |
| The message after the fallback, without an email too | Doc, Google account; `SettingsOutcomeMessagesTest`: `signing in to an existing account without an email falls back to the linked message` |
| A linked row does nothing | Doc, Google account; ADR 0006; `VMTest`: `link intent is ignored once the account is linked` |
| The read waits for the stored session | Doc, Google account; `SupabaseAccountRepositoryTest`: `reading the current account waits for the stored session to load first` |
| Not loaded yet reads as not linked | Doc, Limits |
| A row is disabled while it links, exports or restores | file: `SettingsSectionParts.kt`, `SettingsRow` |
| Cancelled, no credentials, any other failure | Doc, Failures; `VMTest`: the `LinkGoogleAccount ...` and `a failing link ...` cases |
| The nonce and the foreground activity | file: `GoogleCredentialClient.kt`, `ActivityGoogleSignInLauncher.kt` |
| The web client id comes from `google-services.json` | Doc, Not in the code |
| The balance comes from the server, stored before the status is read | Doc, AI balance; `RemoteWordSuggestionRepositoryTest`: `suggest records the exhausted balance carried by a payment required reply` |
| A reply without a balance keeps the old one | Doc, AI balance (the last reply that had them); same test: `suggest records nothing when the reply carries no credits` |
| Both numbers or neither | file: `DataStore.kt`; `DefaultGenerationCreditsRepositoryTest`: the two `a store holding only ...` cases |
| Valid until the reset; the phone's day is not used | Doc, AI balance; `VMTest`: `a reading whose reset has already passed leaves the balance unknown` |
| Suggest reads it too | Doc, AI balance |
| The balance row does nothing; the reset shows in the phone's time zone | file: `AccountSection.kt` |
| The build row copies; "Copied" shows below Android 13 | file: `SettingsRoute.kt` |
| How the ViewModel and the route share the work | file: `SettingsViewModel.kt`, `SettingsRoute.kt` |

Added, because the code or a test holds it and the old doc did not say it: what a restore replaces, that it is one transaction (`RoundTrip`: `transaction rollback preserves database on mid-import failure`), the two versions (`Import`: `import of schema v1 backup seeds FSRS fields from legacy SM-2 columns`), and what a backup leaves out.

Left with no row, in all four docs, because they are lists and not rules: key files, dependencies, state fields, intents, effects, string names, icons and layout.

### Statements the code contradicts, not carried over

- Study, "shows every due flashcard exactly once": new cards over the limit are held back, and a second tap can skip a card.
- Study, `totalCount` "equals the due count Today shows": only if no card changes in between.
- Study, the speaker is "disabled until `isTtsReady`": without a usable English voice it stays disabled.
- Study, "Speech never outlives the word it belongs to": it does when the next card also asks English to Spanish.
- Suggest, debug builds "keep producing batches": after about 30 in 60 days, a repeated situation gives an empty one.
- Suggest, "never repeats a situation or item shown in the last 60 days": the app drops repeated items only. For a situation it only asks the AI.
- Suggest, "shown": the history holds what was stored, even if nobody saw it.
- Suggest, "It is reached from two places": the same doc lists three.
- Suggest, `Retry` discards the situation for a new one: "Try again" exists only when there are no words.
- Suggest, every card created is sent to the AI: not when a later word of the same selection fails.

Dropped, but not contradicted: Settings said it is "the only feature that interacts with OS `Uri`s". It is a detail, and nothing depends on it.

The old docs used `Hoy` in places. The new ones use the English names, as in ticket 47.

### Defects found, not fixed

1. **A backup made after deleting a card can be impossible to restore.** `Export.sq` leaves out deleted cards but exports every example and review, and the app turns foreign keys on (`StorageModule.kt`, `csm`). A temporary test deleted a card with one example, exported, and imported with foreign keys on: `SQLITE_CONSTRAINT_FOREIGNKEY`. The existing tests pass because their database has foreign keys off. This one can lose data on a new phone.
2. **A second tap on a grade skips a card.** `StudyViewModel.processReviewAnswer` has no guard while `update` runs. First tap: `update` waits for the disk. Second tap: the same `currentItem` is graded again. Both then call `showNextCard`. A temporary test with a save of 20 ms had the order `b, a, c`, saved `b` twice and showed `c`, with 2 reviewed.
3. **A long saved sentence stops Suggest.** The server accepts 64 characters for each of the `recent_words`, and the app sends the last 20 words as they are. Read in `schema.ts` and `RemoteWordSuggestionRepository.kt`, not run.
4. **Words saved before an error in Suggest wait for the next launch** to be enriched, because `EnqueueEnrichment` is sent only at the end. Read in the code, not run.
5. **Copy**: the export row promises a ".hello" file and the app makes a `.json`. The error screen of Suggest blames the connection when the credits ran out.
6. **Not handled**: a failed read in Today or a failed save in Study closes the app. Read in the code, not run.
7. **For the owner to decide**: Suggest has no way to ask for another situation while one word is left.
8. **The speech of a card can go on over the next one.** `StudyScreen` stops it only when `revealedWord` becomes null. When both cards ask English to Spanish, it goes from one word to the other. Found in the review and read in the code, not run. Ticket 51 corrects it.

Both temporary tests were removed.

### Sources of the ADRs

- 0013: `db4c5127`, `15ecdcf1`, `911535db`.
- 0014: `64cfe69f`, and `docs/RESTRUCTURE_PLAN.md` as it was before `b5ce4d76`.
- 0015: `1036dabe`, and the first line of `Suggestion.sq`.

`.scratch/daily-words/spec.md` also rejects a server push for the daily words. That decision belongs to `NOTIFICATIONS_CURRENT.md`, which is in ticket 49.

The review found three sentences that said more than the code does or left a rule out. After it, the old docs were read once more, and the rules that had no row were added to the tables.

### Checks

- No link in the repo named a heading of the four old docs. The new `§` links name headings that exist.
- `scripts/check` green in the hook of each commit. No code changed, so nothing was run on a device.

### Reading order

1. `docs/TODAY_CURRENT.md`: the shortest one.
2. `docs/adr/0013-new-cards-have-a-daily-limit-that-can-be-extended.md`: the limit that Today and Study share.
3. `docs/STUDY_CURRENT.md`: the session.
4. `docs/adr/0014-a-session-starts-and-ends-without-asking.md`: why there is no confirmation.
5. `docs/SUGGEST_CURRENT.md`: the suggested words.
6. `docs/adr/0015-suggested-words-are-kept-and-fetched-outside-the-screen.md`: why the same words stay.
7. `docs/SETTINGS_CURRENT.md`: its first limit is defect 1.
