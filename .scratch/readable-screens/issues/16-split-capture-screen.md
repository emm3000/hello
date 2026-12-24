# 16: Capture: split the screen by what the reader looks for

Status: done
Device: emulator
Blocked by: None
**Branch:** refactor/16-split-capture-screen

`CaptureScreen.kt` has 601 lines and `CaptureContent` fails two limits. The owner reviews by eye and must find a piece by its file name.
States: empty, text typed, manual fields open, recent list with a pending, a ready and a failed card, offline. `docs/CAPTURE_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [x] `CaptureScreen.kt` is the frame; the input, the mode row with the manual fields, and the recent list each have a file named after what the user sees; previews are in `CaptureScreenPreview.kt`. No file in the package is over 300 lines.
- [x] `rg 'CaptureScreen.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [x] `EnrichmentFailureMessage.kt` keeps its name, package and signature: the card detail screen imports it, and ticket 17 runs in the same wave.
- [x] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [x] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/16-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [x] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [x] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [x] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [x] `scripts/check` green

## Comments

Done on `ac88a587`, emulator `emulator-5620` (hello-1). Before is `9bd1dd06`, the base of the branch.

Reading order, all in `app/src/main/kotlin/com/emm/hello/newfeatures/capture/`:

1. `CaptureScreen.kt`: the frame. Dictation and snackbar, then header, the order of the pieces, and Save.
2. `CaptureWordField.kt`: the word field and its mic.
3. `CaptureManualMode.kt`: the mode row, and the two fields it opens.
4. `CaptureRecentList.kt`: the recent list, its rows, and the highlight of a new capture.
5. `CaptureDeckPicker.kt`: the "Saving to" picker. It was a private `CaptureDestination`, the same name as the route's composable.
6. `CaptureScreenPreview.kt`: the preview.

Moved by more than copy and paste, so worth a closer look:

- `rememberNewCaptureHighlight` holds the effect that ran in `CaptureContent`. The screen passes what else happens on a new capture: focus on the word and keyboard shown.
- The effect that focuses the translation field when its error appears now lives in `CaptureManualFields`, which is composed only in manual mode, so its `isManual` check is gone.
- `24.dp`, `16.dp`, `12.dp` and `8.dp` became the spacing tokens of the same value. `44.dp`, `10.dp`, `6.dp` and `13.sp` have no equal token and stay.

Evidence, in `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/`, a pair `16-<state>-9bd1dd06.png` and `16-<state>-ac88a587.png` for each state: `empty`, `typed`, `manual`, `manual-error`, `manual-saved`, `preparing`, `ready-failed`, `offline`. `offline` shows a pending, a failed and a ready card together.

- Every pair differs in 0 pixels, status bar left out. Two runs of the old version also differed in 0. Each state was captured in several frames because the caret blinks, and the closest frames were compared.
- The accessibility tree (texts, descriptions, bounds) is identical in every state except `preparing`, where the tree was read after the card had already failed, both in the second run of the old version and on the branch. Its pixels are identical.
- Animation scales were 0 for the pairs. With them at 1, `16-new-capture-highlight-ac88a587.png` shows the highlight on a new row; it faded over the next frames, the word field took the focus and the keyboard came up. This was seen only on the branch.
- `scripts/file-length`, `detekt`, the unit tests and `:app:assembleDebug` passed. No test changed.

Not run: the "Saving to" picker (hello-1 has a single deck), a dictation in progress, the snackbars, the save spinner, and font scale 1.3.

Found on the way, not fixed: the keyboard covers Save. With the keyboard open, a word is saved only with the Send key or by closing the keyboard first.
