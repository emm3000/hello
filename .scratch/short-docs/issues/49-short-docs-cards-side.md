# 49: Docs: shorten the card, deck, startup and backend docs

Status: done
Device: none
Blocked by: 46, 47
**Branch:** docs/49-short-docs-cards-side

Apply the rule of ticket 47 in `docs/README.md` to `LIBRARY_CURRENT.md`, `CARD_DETAIL_CURRENT.md`, `EDIT_FLASHCARD_CURRENT.md`, `DECK_CURRENT.md`, `STORE_CURRENT.md`, `ONBOARDING_CURRENT.md`, `NOTIFICATIONS_CURRENT.md`, `AI_BACKEND_CURRENT.md` and `ANALYTICS_CURRENT.md`. `CAPTURE_CURRENT.md` is the example to follow. Row 3: a judgment per line.
Trap: the last three hold few lists. The event table of `ANALYTICS_CURRENT.md` backs the Play Data safety form, and the run and deploy steps of `AI_BACKEND_CURRENT.md` are not in any code: both stay.

## Acceptance
- [x] One commit per doc. The target is 40 to 80 lines each, except the three above; a rule is never dropped to reach it.
- [x] The comments have, per doc, the same table as ticket 47: every rule, failure case and limit of the old doc and where it is now.
- [x] A decision with a rejected alternative becomes an ADR with the next free number; the second branch to land renumbers its own.
- [x] A statement the code contradicts is not carried over; the comments list it.
- [x] No link to a heading that no longer exists; `scripts/check` green

## Comments

Nine docs, one commit each, and four new ADRs (0016 to 0019). No code changed.

| Doc | Lines before | Lines now |
|---|---|---|
| `LIBRARY_CURRENT.md` | 163 | 46 |
| `CARD_DETAIL_CURRENT.md` | 126 | 61 |
| `EDIT_FLASHCARD_CURRENT.md` | 121 | 57 |
| `DECK_CURRENT.md` | 163 | 34 |
| `STORE_CURRENT.md` | 94 | 41 |
| `ONBOARDING_CURRENT.md` | 109 | 44 |
| `NOTIFICATIONS_CURRENT.md` | 106 | 71 |
| `AI_BACKEND_CURRENT.md` | 181 | 122 |
| `ANALYTICS_CURRENT.md` | 66 | 55 |

`DECK_CURRENT.md` is under 40 lines because it has few rules.

### Where each rule, failure case and limit is now

"Doc" is the new doc, with its section. A test is named when it holds the rule. Rows marked `file` left the doc because one file shows them.

**`LIBRARY_CURRENT.md`** (`UseCaseTest` is `SearchLibraryUseCaseTest`, `VMTest` is `LibraryViewModelTest`)

| Old doc said | Now |
|---|---|
| Lists every card that is not deleted, newest first | Doc, What it is for; `Flashcard.sq`, `libraryFlashcards` |
| The densest screen, for browsing | Doc, What it is for; `DESIGN_BRIEF.md` |
| Opens from Today, and from the Store with the deck chosen | Doc, What it is for; `VMTest`: `an initial deck filter is applied from the start` |
| Matches the word, the translation or the meaning | Doc, Search; `UseCaseTest`: the four `invoke matches ...` cases |
| Ignores case and accents on both sides | Doc, Search; same cases |
| The matching is in `:domain` | Doc, Search; ADR 0005 |
| The deck narrows first, then the text; the order is kept | Doc, Search; `UseCaseTest`: `invoke combines the deck filter and the query`, `invoke preserves the order the repository emits` |
| A blank search returns everything | `UseCaseTest`: `invoke with a blank query returns the whole library` |
| The search waits 200 ms | file: `LibraryViewModel.kt`; its effect is in Doc, Limits |
| The chips show only with more than one deck | Doc, Search |
| `FiltersCleared` resets the text and the deck | Doc, Search ("All", while a deck is chosen) and Failures |
| Tapping the chosen deck again clears it | file: `LibraryViewModel.kt` |
| A blank translation is not drawn; the header counts the visible cards | file: `LibraryRow.kt`, `LibraryScreen.kt` |
| A deleted deck takes its cards out of the list | `DECK_CURRENT.md`, Rules |
| "Preparing…", "Failed", or the next review; the cause is never shown | Doc, Rows |
| "new", "due today" and "in N days" | Doc, Rows; `VMTest`: the five `a review ...` and `a card ...` cases |
| The labels use the time of the last list, not of the drawing | Doc, Limits; `VMTest`: `a library emission lands in state with the clock's reference time` |
| Empty and no results are told apart by the filter, with no count | Doc, Failures |
| The empty headline must contain the underlined words in each language | `EmptyLibraryHeadlineTest` |
| Library takes no part in the undo | Doc, Changes made elsewhere |
| The row does not show the deck | Doc, Limits |
| A missing or unknown failure code reads as technical | `CAPTURE_CURRENT.md` §When the AI fails |
| Read-only | Doc, What it is for (lists and searches) |

**`CARD_DETAIL_CURRENT.md`** (`VMTest` is `FlashcardDetailViewModelTest`)

| Old doc said | Now |
|---|---|
| Loads on `Load`, each time the screen comes back, not with `ON_RESUME` | Doc, Loading; `VMTest`: `nothing loads until Load is sent` |
| Follows the card while it is open | Doc, Loading; `VMTest`: `the card reflects changes to it while it is open` |
| No card while loading, or an error: message and back | Doc, Failures; `VMTest`: `load failure emits load failed effect with message` |
| No card after loading is ignored | file: `FlashcardDetailViewModel.kt`, `observeFlashcard` |
| The spinner shows until the card is loaded | file: `FlashcardDetailScreen.kt` |
| One action at most for each cause | Doc, A card the AI has not prepared; ADR 0012; `VMTest`: `each failure cause offers its own action` |
| Credits: no action before the reset, "Try again" after it or with no reset stored | Doc, same section; `VMTest`: the two `exhausted credits ...` cases; `EnrichmentFailureCauseTest` |
| Retry checks again and moves only that card | Doc, same section; `RetryEnrichmentUseCaseTest`; `VMTest`: `try again moves only this card back to pending and enqueues its enrichment` |
| Retry uses the same kept work as Capture | Doc, same section; ADR 0011 |
| Offline, the work waits and the card reads "Preparing…" | Doc, same section |
| A failed retry shows a message | Doc, Failures; `VMTest`: `a failed retry shows a message` |
| "Write it myself" opens Edit | Doc, same section |
| Speech is outside MVI on purpose, and stops on leaving | Doc, Speech |
| US English only, so the Spanish text has no speaker | Doc, Speech |
| The speakers are disabled until the voice is ready | Doc, Limits (the case where it never is) |
| Only the first example | Doc, What it shows |
| "You typed" only when it is not the word, ignoring case | Doc, What it shows |
| "You typed" is skipped when `capturedInput` is blank | Doc, What it shows: only `CaptureFlashcardUseCase` stores it, and `ImportBackupDataSource` does not keep it |
| The AI changes the word, never `capturedInput` | Doc, What it shows |
| A rotation starts the loading once more | Doc, Loading (each time the screen comes back) |
| The speaker is disabled when the word is blank | file: `CardBody.kt` |
| Blank parts are not drawn | file: `CardBody.kt` |
| Delete asks, deletes, offers the undo and goes back | Doc, Delete |
| A failed delete shows a message | Doc, Failures |

**`EDIT_FLASHCARD_CURRENT.md`** (`SaveTest` is `EditFlashcardSaveTest`, `VMTest` is `EditFlashcardViewModelTest`)

| Old doc said | Now |
|---|---|
| A save writes only the fields changed since the form opened (ticket 45) | Doc, What a save writes; ADR 0016; `VMTest`: `Submit sends only the fields the user changed` |
| A field typed blank is a change | Doc, same section; `SaveTest`: `clearing fields blanks them and leaves the others` |
| A blank word is refused; a blank meaning is accepted | Doc, same section and Failures; `VMTest`: `a blank word invalidates the form` |
| Fields not in the form cannot be touched | Doc, same section; `SaveTest`: `an edit of only the translation changes nothing else on the card or its examples` |
| One transaction | Doc, same section; `SaveTest`: `an edit whose example cannot be stored saves nothing and can be saved again` |
| A changed sentence is saved with the translation the form shows | Doc, The example; ADR 0016; `SaveTest`: `a sentence changed after the AI replaced the example keeps the translation the form shows` |
| A sentence typed while the AI writes gets a blank translation | Doc, The example; ADR 0016; `SaveTest`: `a sentence typed while the AI finishes is stored with a blank translation` |
| A translation changed alone is sent alone | Doc, The example; `SaveTest`: `an example translation typed while the AI finishes keeps the AI's sentence` |
| The first example as stored now: created, changed or deleted; the others stay | Doc, The example; `SaveTest`: `clearing both example fields removes that example and keeps the next one` |
| A form left open keeps what the AI wrote | Doc, What a save writes; `SaveTest`: `a form saved untouched after the AI finishes keeps everything the AI wrote` |
| A changed translation or meaning completes the card | Doc, When the card becomes complete; `SaveTest`: `a translation typed while the AI fails completes the card and clears its failure` |
| Other edits keep the status; the AI then uses the new word | Doc, same section; `SaveTest`: `a failed card whose word is corrected stays failed` |
| Correcting only a word from Suggest leaves it to the AI | Doc, same section; `SaveTest`: `a suggested word corrected with its translation untouched is prepared again by the AI` |
| An edit while the AI answers | Doc, same section, link to Capture |
| Close does not save | Doc, Leaving; `VMTest`: `CloseClicked emits NavigateBack` |
| Delete leaves the form and the detail; `deckId` is there for that | Doc, Leaving |
| Undo restores the card as last saved; unsaved text is lost | Doc, Leaving; `ARCHITECTURE.md` §Undo after a delete (a deck deleted since) |
| A load error: message, empty form | Doc, Failures; `SaveTest`: `a form whose card could not be read writes only what was typed` |
| A save error: message, the text stays | Doc, Failures; `VMTest`: `Submit failure resets isSubmitting and reports the error` |
| A delete error: message, no undo, the text stays | Doc, Failures; `VMTest`: `a failed delete reports the error, offers no undo and keeps the typed fields` |
| Only the first example can be edited | Doc, Limits |
| Save is disabled while loading or saving | file: `EditFlashcardScreen.kt`, `EditFlashcardViewModel.kt` |
| A save that works shows a message and goes back | file: `EditFlashcardViewModel.kt` |

Added from the comments of ticket 45: a completed card cannot be sent to the AI again (Doc, Limits). Left there: cards that older versions erased are not repaired.

**`DECK_CURRENT.md`** (`VMTest` is `NewDeckViewModelTest`)

| Old doc said | Now |
|---|---|
| Decks are optional and managed in Settings | Doc, What it is for; ADR 0017 |
| The cards of a deck are Library filtered | Doc, What it is for; ADR 0017 |
| One form creates, renames and deletes | Doc, What it is for |
| The last deck cannot be deleted | Doc, Rules; `SoftDeleteDeckUseCaseTest`: `deleting the last live deck is refused`; `VMTest`: `the only live deck cannot be deleted` |
| Deleting a deck deletes its cards and examples | Doc, Rules; `RestoreDeckRepositoryTest`: `softDeleteDeck cascades to examples and restoreDeck brings them back` |
| The undo restores the deck by its time | Doc, Rules; same test: `restoreDeck does NOT restore a card deleted earlier with a different timestamp` |
| Tags: lowercase, trimmed, no repeats, no blanks | Doc, Rules; `VMTest`: `tags changed normalizes tags before updating state`, `tags changed removes blank tags` |
| Enter or a comma adds a tag | Doc, Limits |
| A confirm in create mode never reaches the repository | `VMTest`: `confirming delete in create mode never reaches the repository` |
| The name is required | Doc, Failures |
| Save is ignored, and Delete hidden, while loading | file: `NewDeckViewModel.kt`, `NewDeckUiState.kt` |
| A save or a delete that works goes back to Decks | file: `NewDeckViewModel.kt` |
| With no decks, the screen offers "New deck" | file: `DecksScreen.kt` |
| Load, create, save and delete errors show a message | Doc, Failures; `VMTest`: `submit failure emits show message and stops loading` |
| The name field takes the focus on create | file: `DeckForm.kt` |
| Decks opens the Store | Doc, Rules |

**`STORE_CURRENT.md`** (`InstallTest` is `InstallCuratedDeckTest`)

| Old doc said | Now |
|---|---|
| The decks are in the app; nothing is downloaded | Doc, What it is for |
| The order is a study ladder | Doc, The catalog |
| The six decks by name | file: `BundledCuratedDeckCatalog.kt` |
| The id is `curated-<id>`, and "installed" means that id is live | Doc, The catalog; `InstallTest`: `an installed deck keeps the catalog's id, texts and tags` |
| All or nothing, after every note is validated (ticket 43) | Doc, Installing; ADR 0018; `InstallTest`: the three `... cannot be saved leaves nothing ...` cases; `InstallCuratedDeckUseCaseTest`: `an invalid later note fails and saves nothing` |
| An unknown id fails | `InstallCuratedDeckUseCaseTest`: `an unknown curated id fails and saves nothing` |
| A failure leaves nothing, and Install is offered again | Doc, Failures; same cases |
| Leaving cancels, unless the last card is past | Doc, Installing; `InstallTest`: `leaving in the middle of an install leaves nothing and Install is offered again` |
| A live deck is left as it is, so deleted cards stay deleted | Doc, Installing; `InstallTest`: `a card the user deleted does not come back when its deck is installed again` |
| A deck an older version left halfway stays; delete it and install again | Doc, Limits; `InstallTest`: `a deck left halfway by an older version stays as it is` |
| A deleted deck installs from scratch; old edits and history are gone | Doc, Installing; `InstallTest`: `a deleted deck can be installed again and is whole` |
| Cards one millisecond apart | Doc, Installing; `InstallTest`: `the library lists an installed deck in catalog order, last note first` |
| "Open deck" opens Library filtered | Doc, Opening; `StoreViewModelTest`: `opening an installed deck targets the library filtered by that deck` |
| Installing the same deck twice at once is ignored | file: `StoreViewModel.kt` |
| A second install moves the progress | Doc, Limits |
| No empty or error state | file: `StoreScreen.kt` (the catalog is never empty) |
| The only entry is Decks | Doc, What it is for |
| The tags are hidden once the deck is installed | file: `StoreDeckCard.kt` |

**`ONBOARDING_CURRENT.md`** (`SeedTest` is `DefaultSeedDataInitializerTest`, `VMTest` is `OnboardingViewModelTest`)

| Old doc said | Now |
|---|---|
| Two independent flags | Doc, Rules |
| Startup: identity, seed, ready, pending work; error on failure | `LOCAL_FIRST.md` §Startup; `CAPTURE_CURRENT.md` (pending work); `AppStartupCoordinatorTest` |
| The five-second limit | Doc, Failures; same test: `a startup that hangs reports a timeout instead of loading forever` |
| "Start" stores the flag first, on disk | Doc, The welcome screen; `VMTest`: `StartClicked without permission marks welcome seen and emits RequestNotificationPermission` |
| Any answer goes to Today and changes no setting | Doc, same section; `VMTest`: `NotificationPermissionSettled emits NavigateToToday without marking welcome seen` |
| The answer itself is ignored and the permission is not read again | Doc, same section; same test |
| The other preferences are written without waiting | file: `DataStore.kt` |
| Why it is asked here | Doc, same section |
| Settings shows the blocked row | Doc, same section, link to Settings |
| Existing installs are asked only from Settings | Doc, same section: only "Start" asks here |
| No question below Android 13 | Doc, same section |
| Back does not return; back on the welcome closes the app and stores nothing | Doc, same section |
| Flag set: do nothing (ticket 46) | Doc, The starter deck; `SeedTest`: `a starter deck the user deleted does not come back` |
| Decks but no flag: no seed; one deck becomes the default | Doc, same section; `SeedTest`: `a user's only deck becomes the default when there is no flag, and nothing is seeded` |
| No decks and no flag: seed, default, flag | Doc, same section; `SeedTest`: `a new install gets the starter deck as its default deck` |
| One transaction; the two states after a stop | Doc, same section; ADR 0018; `SeedTest`: `the start after a cancelled one seeds the whole deck`, `the start after a stop between the saved deck and the flag chooses that deck and adds no copy` |
| A short deck from an older version stays short | Doc, Limits; ADR 0018 |
| The insert is shared with the Store | Doc, same section |
| The cards are new | Doc, same section; `SeedTest`: `a starter card keeps its texts and its example, and is ready to study` |
| The cards are not translated on purpose; the deck name is | Doc, same section |
| `:data` does not read Android resources | file: `StartupModule.kt` |

**`NOTIFICATIONS_CURRENT.md`** (`ScheduleTest` is `StudyReminderScheduleTest`)

| Old doc said | Now |
|---|---|
| Nothing is pushed from a server | Doc, What it is for; ADR 0019 |
| Ids, channels, work names, default times | file: `StudyReminderChannel.kt`, `DailyWordsChannel.kt`, and `StudyReminderSettings.kt` and `DailyWordsSettings.kt` for the times; "on by default" stays in Doc, What it is for |
| An existing channel keeps its name | Doc, Channels |
| Both channels are created at start, and again before each notification | file: `App.kt` and the two workers |
| The pinned time is read without blocking the main thread | file: `DailyWork.kt` |
| 24-hour work with no conditions, time pinned, forgotten after the run | Doc, Schedule |
| A settings change always pins the next time | Doc, Schedule; `ScheduleTest`: the three `target ...` cases |
| A start pins it unless a late run is waiting | Doc, Schedule |
| The six hours | Doc, Schedule; `ScheduleTest`: `a run just under six hours late is kept`, `a run six hours late or more is dropped` |
| Off cancels; no weekday cancels | Doc, Schedule |
| Study reminder: count, nothing with zero or with notifications off, retry on failure | Doc, What a run does, Permission and Failures |
| Daily words checks the notification before spending a credit | Doc, What a run does |
| Off, or not a chosen weekday: stops | Doc, Schedule; `PrepareScheduledDailyWordsUseCaseTest` |
| An unseen batch is shown again | Doc, What a run does |
| Never tried again; an offline day is silent | Doc, Failures |
| Debug uses canned words | Doc, What a run does |
| Permission: the two places; the system switch counts; the work stays | Doc, Permission |
| Tap: target over Today; no repeat on rotation; dropped before the welcome | Doc, Tapping a notification |
| Different request codes | Doc, Tapping a notification |
| The four known limits | Doc, Limits |
| Verify on a device | Doc, Not in the code, whole |
| How the settings are stored | file: `DataStore.kt` |

**`AI_BACKEND_CURRENT.md`**

| Old doc said | Now |
|---|---|
| One server path; the app holds no key; cards are not stored there | Doc, What it is for; ADR 0007 |
| The order of the checks | Doc, Who can ask; file: `generate-note/index.ts` |
| Anonymous user on the first call; a failed refresh makes no new user | Doc, Who can ask; ADR 0009 |
| Google keeps the user, or changes to the existing one | Doc, Who can ask; ADR 0006 |
| The session is saved, and refreshed when it is about to expire | file: `SupabaseSessionInitializer.kt` |
| App Check: this project only; debug token; Play Integrity | Doc, Who can ask |
| One credit, taken first, never returned | Doc, Credits; ADR 0008 |
| The allowance, its default, the UTC day | Doc, Credits |
| The single SQL update | Doc, Credits |
| What each of the four tables holds | file: `supabase/migrations/`; the ones with a rule are in Doc, Credits, Note cache and Providers |
| Only the service role runs `consume_generation` | Doc, Credits |
| Row level security, no policies, no rights | Doc, Credits |
| `generation_events` never counts credits | Doc, Credits |
| Cache: shared, free, also with no credits | Doc, Note cache |
| The key, the versions, the 24 hours of a refusal | Doc, Note cache; the exact fields, and that `previous_issues` is not one: `cache.ts` |
| `previous_issues`: no cache read, another credit, replaces the note | Doc, Note cache |
| Each provider once; validated; other failures move on | Doc, Providers |
| A missing key moves on to the next provider | Doc, Providers ("any other failure"); file: `providers.ts` |
| `Retry-After` up to 24 hours, saved for both functions | Doc, Providers |
| The provider table; which one gets a strict schema | file: `providers.ts` |
| The 100-second wait | Doc, Providers |
| A refusal is a `200` in Spanish | Doc, The contract with the app |
| `meta`, and when it is `null` | Doc, The contract with the app; its fields: `envelope.ts` |
| Request fields | file: `schema.ts` |
| The table of errors | Doc, Failures, whole |
| `retry_after` is ignored; waits from five minutes | Doc, Limits |
| Suggest is not tried again | Doc, Failures |
| The credit cannot be checked: `503`, no provider | Doc, Failures |
| Signing certificates, configuration, run it locally, deploy | Doc, Not in the code, word for word |
| The two known limits | Doc, Limits |

**`ANALYTICS_CURRENT.md`**

| Old doc said | Now |
|---|---|
| No event carries text of the user | Doc, Rules |
| The event table and its notes | Doc, Not in the code, word for word |
| Release sends, debug only logs; automatic events | Doc, What it is for and Rules |
| No advertising ID, the three permissions removed | Doc, Rules |
| Watching events in debug | Doc, Not in the code, word for word |
| `enrichment_failed` has no test where it is recorded | Doc, Limits |
| What the tests cover | `AnalyticsPayloadTest` and the ViewModel tests |

Left with no row, because they are lists and not rules: key files, types of the state fields, intents and effects, string names, and the sizes and order of the layout.

### Statements the code contradicts, not carried over

- Card Detail "opens from Library": it also opens from the recent list in Capture.
- Store: Library "keeps the catalog order". Library shows the newest card first, so the last note is on top.
- Onboarding "runs once per install": see defect 1.
- Notifications: the worker asks `PrepareDailyWordsUseCase`. It asks `PrepareScheduledDailyWordsUseCase`, which checks the switch and the weekday first.
- AI backend: "Both functions write a telemetry row". A request refused for lack of credits, or whose credits cannot be checked, writes none.

### Defects found by reading, not run and not fixed

1. `AppStartupCoordinator` reads the welcome flag once per process. In the process where the user taps "Start" it stays `false`. So a tap on a notification loses its target, and if the activity is closed and opened again in that process, the welcome screen shows again. In the Limits of Onboarding and Notifications. Ticket 53.
2. `NewDeckViewModel`: when reading a deck throws, the form stays open and empty. Typing a name and saving erases the stored description and tags. If the deck was deleted, the save is refused and nothing is erased. In the Limits of Decks. Ticket 54.
3. Library: after the filters are cleared on "No results", "You have no cards yet." can show until the search answers. In its Limits. Ticket 55.
4. Store: with two installs running, the first one to end clears the progress of the other. In its Limits. Ticket 55.
5. `privacy-policy.md` says that word suggestions send only recent words. `RefreshSuggestedWordsUseCase` also sends the situations and words already suggested. They come from the AI, not from the user's cards, but the text is not complete. Ticket 56.
6. A restored backup loses the text the user typed: `ImportBackupDataSource` stores `capturedInput = null`, so "You typed" no longer shows. In What it shows, Card Detail. Found after the review; no ticket yet.

### After the review

Seven sentences were corrected: "You typed" (Card Detail), what the reminder opens and what a late run is (Notifications), the progress of two installs (Store), the deck that could not be read (Decks), the "All" chip (Library) and the closed activity (Onboarding). A second reading of the nine old docs added the missing rows to the tables; most of them name a file, because one file shows the rule.

### Sources of the ADRs

- 0016: ticket 45. The first version of the fix, `0525ecd8`, saved a changed sentence alone.
- 0017: `docs/RESTRUCTURE_PLAN.md` as it was before `b5ce4d76`, and `970166e9`.
- 0018: ticket 43, which rejects counting the cards, and ticket 46.
- 0019: decision 1 of `.scratch/daily-words/spec.md`.

Ticket 48 landed first with its own three ADRs, so these four took the next free numbers.

### Checks

- `scripts/check` green in the hook of each commit. Gradle was skipped, because no Gradle input changed.
- Every `§` link from a doc names a heading that exists, and every `.kt` file the docs name exists.
- The four kept sections of the AI backend were compared with the old text by script: identical, only one heading level deeper.
- Nothing was run on a device or on the hosted project.

### Reading order

1. `docs/EDIT_FLASHCARD_CURRENT.md` and ADR 0016: the densest rules.
2. `docs/STORE_CURRENT.md`, `docs/ONBOARDING_CURRENT.md` and ADR 0018.
3. `docs/DECK_CURRENT.md` and ADR 0017.
4. `docs/CARD_DETAIL_CURRENT.md`, `docs/LIBRARY_CURRENT.md`.
5. `docs/NOTIFICATIONS_CURRENT.md` and ADR 0019.
6. `docs/AI_BACKEND_CURRENT.md`, `docs/ANALYTICS_CURRENT.md`: read down to "Not in the code"; the rest is the old text.
