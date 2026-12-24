# 20: Card: undo a delete made from the edit screen

Status: done
Device: emulator
Blocked by: None
**Branch:** fix/20-undo-delete-from-edit

The dialog promises undo, but `EditFlashcardViewModel.handleDelete` drops the `deletedAt` and emits no `UndoEvent.CardDeleted`. It then goes back to the detail of the deleted card, where a second delete fails. Read in the code, not yet seen on a device.
Deleting from edit must behave like `FlashcardDetailViewModel.deleteFlashcard`: same undo, same landing screen. `docs/EDIT_FLASHCARD_CURRENT.md`, `docs/CARD_DETAIL_CURRENT.md`, `docs/LIBRARY_CURRENT.md`.
Row 4: it can lose user data. No schema change.

Traps:
- Row 3, `di/`: `EditFlashcardViewModel` needs the shared `UndoEventHolder` in `NewModule.kt`.
- Row 3, `navigation/`: only if `Navigator` changes; a new function there needs a case in `NavigatorTest`. Close and Save on edit still return to the detail.
- `LibraryViewModel` is the only collector of `CardDeleted`. A card opened from Today > Capture gets no undo from either screen: out of scope, do not touch `newfeatures/capture/` (ticket 19).

## Acceptance
- [x] The defect is reproduced on the emulator before the first edit; the comments say what was seen.
- [x] `EditFlashcardViewModelTest`: a confirmed delete publishes one `CardDeleted` with the card id and the `deletedAt` the repository returned, then emits `FlashcardDeleted`.
- [x] `EditFlashcardViewModelTest`: a failed delete emits `ShowMessage(R.string.error_delete_card)`, no `FlashcardDeleted` and no `UndoEvent`; the typed fields are kept.
- [x] `LibraryViewModelTest`: `CardDeleted` offers undo; `UndoDeleteCard` restores with that id and `deletedAt`; a failed restore shows `error_restore_card`.
- [x] A `:data` test through `DefaultFlashcardRepository`: delete then restore brings back the card and its examples, with its `ReviewEvent` rows and `ReviewProjection` equal to before.
- [x] Emulator, Library > card > Edit > Delete: lands on Library with "Card deleted" / "Undo" ("Tarjeta borrada" / "Deshacer"). Undo returns a reviewed card with the same next review. Back never shows the deleted card.
- [x] Emulator, Capture > card > Edit > Delete: lands on Capture, as deleting from the detail does.
- [x] Evidence in `.evidence/20-<state>-<shortsha>.png`: dialog, undo offer, card restored.
- [x] `rg 'import androidx.compose.material3.Text$' app/src/main/kotlin/com/emm/hello/newfeatures/card/FlashcardDetailScreen.kt` prints nothing.
- [x] `docs/EDIT_FLASHCARD_CURRENT.md` §Effects and §Delete describe the new behavior; `scripts/check` green

## Comments

**Defect, seen on `emulator-5622` with the unmodified build (`7eaa69bf`).** Library > lantern > Edit > Delete card > Delete landed on the detail of the deleted card, with no undo offer. Deleting again from that detail logged `deleteFlashcard:error Flashcard already deleted`. Back then showed Library without the card.

**Change.** Edit publishes `UndoEvent.CardDeleted` with the `deletedAt` the repository returned, then leaves the edit screen and the detail through the new `Navigator.goBackPast`. Close and Save still return to the detail.

`NewModule.kt` is on the length baseline and may only shrink, so the `EditFlashcardViewModel` registration is now one line with positional `get()`, like its neighbours. The baseline went from 419 to 413.

**Red runs before the fix**
- `a confirmed delete offers undo and then leaves the card`: `missing (1): CardDeleted(flashcardId=card-1, deletedAt=1700000000000)`, `but was: [FlashcardDeleted]`
- `goBackPast removes the destination and everything above it`: `expected:<[RouteA]> but was:<[RouteA, RouteB(id=1)]>`, against a version that went back only once

**Red runs by mutation.** These cover behavior that already worked, so they passed when written. Each was then run against production code broken on purpose, and the code was restored.
- `a failed delete reports the error, offers no undo and keeps the typed fields`, with the error branch emitting `FlashcardDeleted`: `expected: ShowMessage(messageRes=2131820704)`, `but was: FlashcardDeleted`
- `a deleted card offers undo`, with `deletedAt` lost: `but was: ShowUndoCardDeleted(flashcardId=card-1, deletedAt=0)`
- `undo restores the card with the time it was deleted`, with `deletedAt` lost: `argument: 0, matcher: eq(1700000000000), result: -`
- `a failed undo reports the error`, with another message: `expected: ShowMessage(messageRes=2131820710)`, `but was: ShowMessage(messageRes=2131820708)`
- `goBackPast a destination that is not in the back stack does nothing`, without the check: `expected:<[RouteA, RouteB(id=1)]> but was:<[RouteA]>`
- `restoring a deleted card brings back its examples and its review history`, without restoring the examples: `expected:<2> but was:<0>`. The review rows were not mutated separately.

**Emulator, with the fix (`3b8c2ff0`)**
- Library > candle (reviewed, "in 2 days") > Edit > Delete landed on Library with "Card deleted" / "Undo". Undo brought it back "in 2 days"; its card, example, `ReviewEvent` and `ReviewProjection` rows were equal to before.
- The same delete in Spanish showed "Tarjeta borrada" / "Deshacer". Back from there went to Today.
- Capture > pillow > Edit > Delete landed on Capture, and Back went to Today.
- The emulator's original database was put back afterwards.

**Evidence**
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/20-dialog-3b8c2ff0.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/20-undo-offer-3b8c2ff0.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/20-card-restored-3b8c2ff0.png`
- `/Users/emm/AndroidStudioProjects/Hello-undo/.evidence/20-capture-landing-3b8c2ff0.png`

**Seen, not changed.** After the delete, Capture still lists the card under "Your last:" as "Ready". `CaptureViewModel` holds that list in its own state, so a delete from the detail should leave it there too; that path was not run. `newfeatures/capture/` is out of scope here.

**Reading order**
1. `app/src/main/kotlin/com/emm/hello/newfeatures/card/EditFlashcardViewModel.kt`: `handleDelete` publishes the undo event.
2. `app/src/main/kotlin/com/emm/hello/newfeatures/card/EditFlashcardRoute.kt`: where a delete lands.
3. `app/src/main/kotlin/com/emm/hello/navigation/Navigator.kt`: `goBackPast`.
4. `app/src/main/kotlin/com/emm/hello/newfeatures/NewRoot.kt`: passes `deckId` to the edit destination.
5. `app/src/main/kotlin/com/emm/hello/di/NewModule.kt` and `config/file-length-baseline.txt`: the shared `UndoEventHolder`, and the shorter registration.
6. `app/src/test/java/com/emm/hello/newfeatures/card/EditFlashcardViewModelTest.kt`: confirmed and failed delete.
7. `app/src/test/java/com/emm/hello/navigation/NavigatorTest.kt`: `goBackPast`.
8. `app/src/test/java/com/emm/hello/newfeatures/library/LibraryViewModelTest.kt`: the offer, the undo and its failure.
9. `data/src/test/kotlin/com/emm/data/flashcard/DefaultFlashcardRepositoryRestoreTest.kt`: delete and restore of a reviewed card.
10. `docs/EDIT_FLASHCARD_CURRENT.md` and `docs/LIBRARY_CURRENT.md`: the new behavior.
11. `app/src/main/kotlin/com/emm/hello/newfeatures/card/FlashcardDetailScreen.kt`: one unused import removed.
