# 30: Deck: split the new deck screen

Status: ready-for-agent
Device: emulator
Blocked by: 29
**Branch:** refactor/30-split-new-deck-screen

`NewDeckScreen` is over the function limit: it picks the copy, focuses the name, draws the form and shows the delete dialog. Row 2, layout only. Blocked by 29 so the captures compare the same `HTagInput`.
Pattern: `newfeatures/card/`, split by ticket 17. Rules: `ui-components.md`, `principles.md`. Doc: `docs/DECK_CURRENT.md`. `DecksScreen.kt` and `NewDeckViewModel.kt` do not change.

## Acceptance
- [ ] `NewDeckScreen.kt` is the frame; the form (name, description, tags, delete) has a file named after what the user sees; previews are in `NewDeckScreenPreview.kt`.
- [ ] The three labels that depend on create or edit are chosen once, not with three `if`.
- [ ] `rg 'NewDeckScreen.kt' app/detekt-baseline.xml` prints nothing: one entry leaves, none is added.
- [ ] Same strings, sizes, order, semantics and focus: create opens with the name focused and the keyboard up, edit does not. A literal becomes a token only when the value is equal.
- [ ] Pixels are the same before the first edit and on the branch, in `.evidence/30-<state>-<shortsha>.png`, for: create empty (action disabled), create filled with two tags, edit loaded with Delete visible, edit of the only deck (no Delete), delete dialog.
- [ ] Every difference is explained in the comments; states not reached are listed as not run. Defects found go there too, not fixed.
- [ ] `NewDeckViewModelTest` does not change.
- [ ] `docs/DECK_CURRENT.md` lists the new files and no longer says there are no private field composables if that stops being true.
- [ ] `scripts/check` green
