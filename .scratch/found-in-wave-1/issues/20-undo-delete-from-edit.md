# 20: Card: undo a delete made from the edit screen

Status: ready-for-agent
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
- [ ] The defect is reproduced on the emulator before the first edit; the comments say what was seen.
- [ ] `EditFlashcardViewModelTest`: a confirmed delete publishes one `CardDeleted` with the card id and the `deletedAt` the repository returned, then emits `FlashcardDeleted`.
- [ ] `EditFlashcardViewModelTest`: a failed delete emits `ShowMessage(R.string.error_delete_card)`, no `FlashcardDeleted` and no `UndoEvent`; the typed fields are kept.
- [ ] `LibraryViewModelTest`: `CardDeleted` offers undo; `UndoDeleteCard` restores with that id and `deletedAt`; a failed restore shows `error_restore_card`.
- [ ] A `:data` test through `DefaultFlashcardRepository`: delete then restore brings back the card and its examples, with its `ReviewEvent` rows and `ReviewProjection` equal to before.
- [ ] Emulator, Library > card > Edit > Delete: lands on Library with "Card deleted" / "Undo" ("Tarjeta borrada" / "Deshacer"). Undo returns a reviewed card with the same next review. Back never shows the deleted card.
- [ ] Emulator, Capture > card > Edit > Delete: lands on Capture, as deleting from the detail does.
- [ ] Evidence in `.evidence/20-<state>-<shortsha>.png`: dialog, undo offer, card restored.
- [ ] `rg 'import androidx.compose.material3.Text$' app/src/main/kotlin/com/emm/hello/newfeatures/card/FlashcardDetailScreen.kt` prints nothing.
- [ ] `docs/EDIT_FLASHCARD_CURRENT.md` §Effects and §Delete describe the new behavior; `scripts/check` green
