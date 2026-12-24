# 21: Undo: one offer, owned by the app root

Status: done
Device: emulator
Blocked by: 19, 20
**Branch:** fix/21-one-undo-owner-at-the-root

A card deleted after Today > Capture > card gets no undo: only `LibraryViewModel` collects `UndoEvent.CardDeleted`. The offer must appear on whatever screen the user lands on.
Decision: one owner, a ViewModel used by `AppNavigation` in `NewRoot.kt`, with its snackbar host outside `NavDisplay`. It collects, offers and restores; landing screens do none of it.
Rejected: a second collector in `CaptureViewModel`. `rememberViewModelStoreNavEntryDecorator` keeps each back stack entry's ViewModel alive and `LibraryViewModel` collects in `init`, so with Library below Capture (empty Library > "Add a word") both react; Library's effect waits in its `MviViewModel` channel and shows a stale offer later.
`DeckDeleted` moves too: `DecksViewModel` has the same collect, offer and restore code, and two hosts could show two offers at once.
Row 4: a lost event leaves a deleted card or deck with no way back. Row 3 traps: `NewModule.kt`, app-root UI. Read `ARCHITECTURE.md` and the `LIBRARY`, `DECK`, `CAPTURE`, `CARD_DETAIL` and `EDIT_FLASHCARD` `_CURRENT.md`.

Placement, decided by the owner on 2026-12-24: at the bottom, directly above the screen's bottom actions and above the keyboard; on a screen without bottom actions, where it sits today. The offer keeps following the user until it times out, because an early dismissal loses the only way back. The root host cannot know each screen's actions, so a screen that has them reports their height through one small shared piece (for example a modifier). No per-screen offsets written by hand.

Traps:
- Today, Capture and Study keep their actions at the bottom, where today's snackbars sit. The offer lasts up to 10 s and follows the user to the next screen.
- Capture keeps its own host for mic and save errors; the two must not overlap. The KDoc of `UndoEventHolder` names `DecksViewModel` as the collector.

## Acceptance
- [x] `rg -l 'CardDeleted>|DeckDeleted>|undoEventHolder.events' app/src/main` prints at most the new ViewModel; `rg 'UndoDelete|ShowUndo|SnackbarHost' app/src/main/kotlin/com/emm/hello/newfeatures/{library,deck}` prints nothing.
- [x] New ViewModel test: each event gives exactly one offer; undo restores with the same id and `deletedAt`; a failed restore shows `error_restore_card` or `error_restore_deck`; two quick deletes give two offers, in order.
- [x] The undo tests of `LibraryViewModelTest` (from ticket 20) and `DecksViewModelTest` move there with their assertions kept. `KoinModulesTest` passes.
- [x] Emulator, before the first edit: Today > Capture > card > delete shows no offer. After: one offer on Capture from the detail and from edit, and Undo brings the card back.
- [x] Emulator: deleting from Library and from Decks still gives one offer, which stays through the whole pop transition, and Undo restores. With Library below Capture, returning to Library shows no second offer; if no emulator has an empty Library, list it as not run. Do not wipe one.
- [x] By `uiautomator dump` bounds, the offer overlaps no primary action on Library (empty state), Capture (Save, both modes), Today (session ready, nothing due), Decks or Study, and sits above the keyboard on Library search and Capture.
- [x] Process death on Edit or on the detail, then delete: the offer still appears where the user lands. Today `UndoEventHolder` has replay 0 and the restored collector does not exist yet, so the event is lost.
- [x] After a delete, Capture's "Your last:" list no longer shows the card (today `CaptureViewModel` keeps it as Ready, and tapping it shows an error toast); after Undo it is back. A ViewModel test covers both.
- [x] The moved undo tests run the real restore use cases over a fake repository instead of mocking them. `DefaultFlashcardRepositoryRestoreTest` has a blank line before `createReviewedCard`, and `docs/CARD_DETAIL_CURRENT.md` names `R.string.error_delete_card` instead of a literal.
- [x] With the keyboard open on Capture, its own snackbar (mic and save errors) is fully visible above the keyboard; today it sits behind it.
- [x] English and Spanish, font scale 1.0 and 1.3, no new copy. Evidence in `.evidence/21-<state>-<shortsha>.png`.
- [x] The docs above describe the new owner; no entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`.
- [x] `scripts/check` green

## Comments

**Defect, seen on `emulator-5620` with the unmodified build (`e8fc9abb`).** Today > Capture > a new card > Delete landed on Capture with no offer. "Your last:" still listed the card as "Ready".

**Change.** `UndoOfferHost` wraps every screen from `NewRoot`. Its ViewModel is the only collector of both events, keeps the offers in order, and restores. Library and Decks lost their collector, effect, intent and snackbar host.

Three choices worth a look:
- The waiting offers are state, not effects. A rotation used to lose the offer; now it shows it again. A process death while the offer is on screen still loses it, as before.
- A screen reports the area of its actions, not only a height. The offer moves up only when it would cover that area, so the "New deck" button lifts it at the end of a long list and not from the middle of a short one.
- `settings/` and `suggest/` got the one-line modifier too: the offer follows the user there, and both keep something at the bottom.

`UndoEventHolder` still has no replay. After a process death the host creates the collector before the restored screen, so nothing had to be persisted or replayed.

**Red runs.** Each first ran against a stub with no behavior.
- `a deleted card gives exactly one offer`: `missing (1): CardDeleted(flashcardId=card-1, deletedAt=1700000000000)`, `but was: []`
- `a deleted deck gives exactly one offer`: `missing (1): DeckDeleted(deckId=deck-1, deletedAt=1700000000000, deckName=Viajes)`, `but was: []`
- `two quick deletes are offered one after the other, in order`: `missing (2)`, the card and then the deck
- `undo restores the card with the time it was deleted`: `missing (1): (FlashcardId(value=card-1), 1700000000000)`, `but was: []`
- `undo restores the deck with the time it was deleted`: `missing (1): (DeckId(value=deck-1), 1700000000000)`, `but was: []`
- `a failed card restore reports the error` and `a failed deck restore reports the error`: `No value produced in 3s`
- `the offer sits directly above the bottom actions`: `expected: 2116`, `but was: 2300`
- `bottom actions that end just inside the space of the offer still push it up`: `expected: 1950`, `but was: 2300`
- `the offer clears a message that is itself above the bottom actions`: `expected: 1916`, `but was: 2300`
- `the offer never leaves the top of the screen`: `expected: 200`, `but was: 2300`
- `a deleted card leaves the recent captures and undo brings it back in its place`: `unexpected (1): FlashcardId(value=card-2)`
- `clicking a capture whose card was deleted opens nothing`: `Expected no events but found Item(OpenCard(cardId=card-2, deckId=deck-1))`
- `deleting the newest capture does not announce an older one as new`, with the id read from the visible list: `expected: FlashcardId(value=card-2)`, `but was: FlashcardId(value=card-1)`

**Red runs by mutation.** The stub already passed these, so production code was broken on purpose and put back.
- `an expired offer is gone and restores nothing`, with expiry restoring instead: `expected: null`, `but was: CardDeleted(flashcardId=card-1, deletedAt=1700000000000)`
- `an area with no size does not move the offer`, without the filter: `expected: 2300`, `but was: 2250`
- `an action higher on the screen does not move the offer`, without the comparison: `expected: 2300`, `but was: 900`
- `an action that left the screen no longer moves the offer`, with `forget` doing nothing: `expected: 2300`, `but was: 2116`
- `with nothing in the way the offer rests at the bottom` was not mutated.

**Emulator, app code at `8ab14b69`**
- Capture: one offer from the detail and from Edit. Undo brings the card back, its row included, and the keyboard stays closed.
- Library and Decks: one offer, visible through the whole pop, and Undo restores.
- Library below Capture, with an empty Library: the offer showed on Capture and expired there; back on Library there was none.
- Process death on the detail and on Edit (process killed in the background, reopened from the launcher), then delete: the offer appeared on Capture and on Library.
- Rotation with the offer on screen: still there, and Undo restored the card.
- Bounds: the offer ends 22 to 29 px above the next action on Today (ready and nothing due), Study (recall and grade), Capture (both modes) and the end of the Decks list. On the empty Library it is far below the button. With the keyboard open on Library search and Capture it is above the keyboard.
- Capture's microphone message shows above Save with the keyboard open, with the undo offer above it.
- In the middle of a long list the offer still covers a row of Library or Decks, as before.
- English ran at font scale 1.0 and Spanish at 1.3, on Library, Capture, Today, Study and Decks. The other two pairings were not run. Capture's save error was not provoked; it uses the same snackbar as the microphone message.

No Library was wiped. The empty Library, the ten decks and most of the bounds used a second Android user created on the emulator, with its own copy of the app's data, and removed afterwards. The accessibility timeout was raised to 60 s to measure several screens with one offer, and put back. The cards and the deck created in the main user are gone: its original database was put back and its checksum matches.

**Evidence**
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-capture-over-library-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-capture-manual-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-capture-ai-keyboard-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-capture-own-message-keyboard-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-capture-rotated-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-library-empty-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-library-empty-keyboard-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-library-no-second-offer-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-library-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-library-keyboard-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-edit-delete-after-process-death-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-offer-during-pop-8ab14b69.png` (animations slowed 8 times)
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-today-ready-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-today-ready-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-today-nothing-due-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-study-recall-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-study-grade-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-study-recall-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-study-grade-es-font13-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-decks-offer-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-decks-end-of-list-8ab14b69.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/21-decks-es-font13-8ab14b69.png`

**Reading order.** `shared/` is `app/src/main/kotlin/com/emm/hello/newfeatures/shared/`.
1. `ARCHITECTURE.md` §Undo after a delete: the whole behavior in one place.
2. `app/src/main/kotlin/com/emm/hello/newfeatures/NewRoot.kt`: where the host wraps the screens. `AppScreens` and `slideBack` are the old `NavDisplay` block, split.
3. `shared/UndoOfferHost.kt`: shows the current offer and reports the answer.
4. `shared/UndoOfferViewModel.kt`, with `UndoOfferUiState.kt`, `UndoOfferUiIntent.kt` and `UndoOfferUiEffect.kt`: collects, queues, restores.
5. `shared/UndoEventHolder.kt`: only its comment changed.
6. `shared/UndoOfferPlacement.kt`: the modifier the screens use, and where the offer goes.
7. `TodayScreen.kt`, `StudyScreen.kt`, `SuggestScreen.kt`, `SettingsScreen.kt`: one modifier each.
8. `library/` and `deck/`: the old undo code removed; the buttons marked.
9. `capture/CaptureUiState.kt` and `CaptureViewModel.kt`: a deleted capture is hidden, not dropped.
10. `capture/CaptureScreen.kt`: the screen's own snackbar above Save.
11. `app/src/main/kotlin/com/emm/hello/di/NewModule.kt` and `app/detekt-baseline.xml`: the registration, and four entries gone.
12. Tests: `UndoOfferViewModelTest`, `UndoOfferObstaclesTest`, `CaptureViewModelTest`; the undo tests left `LibraryViewModelTest` and `DecksViewModelTest`.
13. The `_CURRENT.md` docs of Library, Deck, Capture, Card Detail and Edit Flashcard.
