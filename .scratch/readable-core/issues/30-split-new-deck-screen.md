# 30: Deck: split the new deck screen

Status: done
Device: emulator
Blocked by: 29
**Branch:** refactor/30-split-new-deck-screen

`NewDeckScreen` is over the function limit: it picks the copy, focuses the name, draws the form and shows the delete dialog. Row 2, layout only. Blocked by 29 so the captures compare the same `HTagInput`.
Pattern: `newfeatures/card/`, split by ticket 17. Rules: `ui-components.md`, `principles.md`. Doc: `docs/DECK_CURRENT.md`. `DecksScreen.kt` and `NewDeckViewModel.kt` do not change.

## Acceptance
- [x] `NewDeckScreen.kt` is the frame; the form (name, description, tags, delete) has a file named after what the user sees; previews are in `NewDeckScreenPreview.kt`.
- [x] The three labels that depend on create or edit are chosen once, not with three `if`.
- [x] `rg 'NewDeckScreen.kt' app/detekt-baseline.xml` prints nothing: one entry leaves, none is added.
- [x] Same strings, sizes, order, semantics and focus: create opens with the name focused and the keyboard up, edit does not. A literal becomes a token only when the value is equal.
- [x] Pixels are the same before the first edit and on the branch, in `.evidence/30-<state>-<shortsha>.png`, for: create empty (action disabled), create filled with two tags, edit loaded with Delete visible, edit of the only deck (no Delete), delete dialog.
- [x] Every difference is explained in the comments; states not reached are listed as not run. Defects found go there too, not fixed.
- [x] `NewDeckViewModelTest` does not change.
- [x] `docs/DECK_CURRENT.md` lists the new files and no longer says there are no private field composables if that stops being true.
- [x] `scripts/check` green

## Comments

Reading order:

1. `NewDeckScreen.kt`: the frame, with the top bar, the headline, the delete dialog and the three labels chosen once by `labelsFor(formMode)`.
2. `DeckForm.kt`: name, description, tags and Delete. `NameField` owns the focus in create mode.
3. `NewDeckScreenPreview.kt`: the two previews, moved without changes.
4. `app/detekt-baseline.xml`: one entry less.
5. `docs/DECK_CURRENT.md`: the new files and the private fields.

Evidence, on `hello-1`, before (`b381b4da`) and after (`afb5a7ce`):

| State | Identical frame pairs | Keyboard, both builds |
|---|---|---|
| create-empty | 13 of 25 | up |
| create-filled | 12 of 25 | up |
| edit-loaded | 4 of 4 | down |
| edit-only-deck | 4 of 4 | down |
| delete-dialog | 4 of 4 | down |

- The only difference is the blinking caret: every pair that differs does so inside one 5 by 48 px box in the focused field, the name in create-empty and the tags in create-filled.
- The `uiautomator` trees, which include focus, bounds and labels, are identical in the five states.
- The base captures come from an APK built from `b381b4da` after the split was written. The set taken before the first edit was replaced because its script never reached the tag field.
- Literals that became tokens of equal value: 32 dp to `spacing.xxl`, 4 dp to `spacing.xs`.
- After the review, `action` in `NewDeckLabels` became `actionLabel`. A rename changes no pixel, so there are no new captures.
- Not run: the loading state, dark theme, Spanish and font scale 1.3. The ticket does not ask for them.
- The deck "Verbs" created for the captures was deleted in the app; "First words" is the only deck again.

Defect found, not fixed: the trash icon of the delete dialog is almost invisible on the light surface. `HAlertDialog` in `core/ui/Dialog.kt` sets no icon color. It looks the same before and after.

Captures:

- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-create-empty-b381b4da.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-create-empty-afb5a7ce.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-create-filled-b381b4da.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-create-filled-afb5a7ce.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-edit-loaded-b381b4da.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-edit-loaded-afb5a7ce.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-edit-only-deck-b381b4da.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-edit-only-deck-afb5a7ce.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-delete-dialog-b381b4da.png`
- `/Users/emm/AndroidStudioProjects/Hello-newdeck/.evidence/30-delete-dialog-afb5a7ce.png`
