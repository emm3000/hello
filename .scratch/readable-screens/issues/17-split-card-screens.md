# 17: Card: split the detail and edit screens

Status: done
Device: emulator
Blocked by: None
**Branch:** refactor/17-split-card-screens

`FlashcardDetailScreen.kt` has 458 lines, and `FieldList` in `EditFlashcardScreen.kt` is over the function limit.
States: detail loaded, detail with a failed enrichment, delete confirmation, edit form, edit form with an empty required field. `docs/CARD_DETAIL_CURRENT.md`, `docs/EDIT_FLASHCARD_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [x] `FlashcardDetailScreen.kt` is the frame; the card body and the enrichment notice have files named after what the user sees; previews are in their own file. No file in the package is over 300 lines.
- [x] `rg 'FlashcardDetailScreen.kt|EditFlashcardScreen.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [x] Nothing under `newfeatures/capture/` changes: ticket 16 runs in the same wave.
- [x] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [x] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/17-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [x] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [x] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [x] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [x] `scripts/check` green

## Comments

Done on `361a5666`, emulator `emulator-5622` (hello-2). Layout only, so no new test; no test file changed.

Reading order, all under `app/src/main/kotlin/com/emm/hello/newfeatures/card/`:

1. `FlashcardDetailScreen.kt`: the frame of the detail screen, with its hue, top bar and menu, loading and delete dialog.
2. `CardBody.kt`: what the card shows, from the word down to "You typed".
3. `EnrichmentNotice.kt`: "Preparing…" or "Failed", the cause and its one button. `EnrichmentNotice` is the former `StatusLine`.
4. `EditFlashcardScreen.kt`: the edit screen. `FieldList` now calls `WordMeaningAndTranslationFields`, `ExampleFields` and `PartOfSpeechAndPhoneticFields`.
5. `FlashcardDetailScreenPreview.kt` and `EditFlashcardScreenPreview.kt`: the previews, moved unchanged.
6. `docs/CARD_DETAIL_CURRENT.md`, `docs/EDIT_FLASHCARD_CURRENT.md`, then the two baselines, which each lose one entry.

Evidence, in `/Users/emm/AndroidStudioProjects/Hello-card/.evidence/`, named `17-<state>-<sha>.png` with `9bd1dd06` for `main` before the first edit and `361a5666` for the branch:

| State | Different pixels |
|---|---|
| `detail-loaded` | 0 |
| `detail-menu` | 0 |
| `detail-failed-technical` ("Try again", "You typed") | 0 |
| `detail-failed-app-check` ("Write it myself") | 0 |
| `detail-delete-dialog` | 0 |
| `edit-form`, at the top | 0 |
| `edit-form-bottom`, at the end | 0 |
| `edit-delete-dialog` | 0 |
| `edit-empty-word` | 0, on the second capture (below) |

- The status bar (top 90 px) is left out. Two runs of `main` compared with each other gave 0 in all nine states.
- `edit-empty-word`: the first branch capture differed in 225540 pixels. The form was scrolled 127 px and the blinking cursor was off, on a machine with load average above 50. The cause of the offset was not isolated. Emptying the field three more times on the branch left the form at the top every time, and the capture taken there with the cursor on matches `main` exactly. The first capture is kept as `17-edit-empty-word-scrolled-361a5666.png`.
- The two failed cards were made by setting the failure columns of two rows in the emulator's database, with the app stopped. The rows were put back afterwards and the dump is identical to the original.
- During one cold start the app showed "Hello isn't responding" ("failed to complete startup", under the same load, before any card screen opened). The next start was fine.
- Not run, outside the listed states: "Preparing…", the credits and word-problem causes, and the loading spinner. Their code moved unchanged.

Defect found, not fixed: deleting from the edit screen shows "You can undo right after", but `EditFlashcardViewModel` never emits an `UndoEvent`, so there is no undo. Only the detail screen offers it.
