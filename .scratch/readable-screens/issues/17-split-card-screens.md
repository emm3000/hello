# 17: Card: split the detail and edit screens

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** refactor/17-split-card-screens

`FlashcardDetailScreen.kt` has 458 lines, and `FieldList` in `EditFlashcardScreen.kt` is over the function limit.
States: detail loaded, detail with a failed enrichment, delete confirmation, edit form, edit form with an empty required field. `docs/CARD_DETAIL_CURRENT.md`, `docs/EDIT_FLASHCARD_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [ ] `FlashcardDetailScreen.kt` is the frame; the card body and the enrichment notice have files named after what the user sees; previews are in their own file. No file in the package is over 300 lines.
- [ ] `rg 'FlashcardDetailScreen.kt|EditFlashcardScreen.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [ ] Nothing under `newfeatures/capture/` changes: ticket 16 runs in the same wave.
- [ ] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [ ] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/17-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [ ] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [ ] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [ ] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [ ] `scripts/check` green
