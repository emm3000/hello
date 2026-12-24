# 21: Undo: one offer, owned by the app root

Status: ready-for-agent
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
- [ ] `rg -l 'CardDeleted>|DeckDeleted>|undoEventHolder.events' app/src/main` prints at most the new ViewModel; `rg 'UndoDelete|ShowUndo|SnackbarHost' app/src/main/kotlin/com/emm/hello/newfeatures/{library,deck}` prints nothing.
- [ ] New ViewModel test: each event gives exactly one offer; undo restores with the same id and `deletedAt`; a failed restore shows `error_restore_card` or `error_restore_deck`; two quick deletes give two offers, in order.
- [ ] The undo tests of `LibraryViewModelTest` (from ticket 20) and `DecksViewModelTest` move there with their assertions kept. `KoinModulesTest` passes.
- [ ] Emulator, before the first edit: Today > Capture > card > delete shows no offer. After: one offer on Capture from the detail and from edit, and Undo brings the card back.
- [ ] Emulator: deleting from Library and from Decks still gives one offer, which stays through the whole pop transition, and Undo restores. With Library below Capture, returning to Library shows no second offer; if no emulator has an empty Library, list it as not run. Do not wipe one.
- [ ] By `uiautomator dump` bounds, the offer overlaps no primary action on Library (empty state), Capture (Save, both modes), Today (session ready, nothing due), Decks or Study, and sits above the keyboard on Library search and Capture.
- [ ] Process death on Edit or on the detail, then delete: the offer still appears where the user lands. Today `UndoEventHolder` has replay 0 and the restored collector does not exist yet, so the event is lost.
- [ ] After a delete, Capture's "Your last:" list no longer shows the card (today `CaptureViewModel` keeps it as Ready, and tapping it shows an error toast); after Undo it is back. A ViewModel test covers both.
- [ ] The moved undo tests run the real restore use cases over a fake repository instead of mocking them. `DefaultFlashcardRepositoryRestoreTest` has a blank line before `createReviewedCard`, and `docs/CARD_DETAIL_CURRENT.md` names `R.string.error_delete_card` instead of a literal.
- [ ] With the keyboard open on Capture, its own snackbar (mic and save errors) is fully visible above the keyboard; today it sits behind it.
- [ ] English and Spanish, font scale 1.0 and 1.3, no new copy. Evidence in `.evidence/21-<state>-<shortsha>.png`.
- [ ] The docs above describe the new owner; no entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`.
- [ ] `scripts/check` green
