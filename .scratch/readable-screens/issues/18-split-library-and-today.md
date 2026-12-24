# 18: Library and Today: split both screens

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** refactor/18-split-library-and-today

`TodayScreen.kt` has 425 lines and `LibraryScreen.kt` 390; about a quarter of each is previews. One commit per screen.
States: library with cards, filtered by deck, search without results; today with cards due and with nothing due. `docs/LIBRARY_CURRENT.md`, `docs/TODAY_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [ ] Each screen file is the frame; the library list row and the today card stack and actions have files named after what the user sees; previews are in `LibraryScreenPreview.kt` and `TodayScreenPreview.kt`. No file in either package is over 300 lines.
- [ ] `rg 'LibraryScreen|TodayScreen' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [ ] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [ ] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/18-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [ ] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [ ] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [ ] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [ ] `scripts/check` green
