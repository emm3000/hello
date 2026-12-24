# 16: Capture: split the screen by what the reader looks for

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** refactor/16-split-capture-screen

`CaptureScreen.kt` has 601 lines and `CaptureContent` fails two limits. The owner reviews by eye and must find a piece by its file name.
States: empty, text typed, manual fields open, recent list with a pending, a ready and a failed card, offline. `docs/CAPTURE_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [ ] `CaptureScreen.kt` is the frame; the input, the mode row with the manual fields, and the recent list each have a file named after what the user sees; previews are in `CaptureScreenPreview.kt`. No file in the package is over 300 lines.
- [ ] `rg 'CaptureScreen.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [ ] `EnrichmentFailureMessage.kt` keeps its name, package and signature: the card detail screen imports it, and ticket 17 runs in the same wave.
- [ ] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [ ] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/16-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [ ] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [ ] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [ ] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [ ] `scripts/check` green
