# 18: Library and Today: split both screens

Status: done
Device: emulator
Blocked by: None
**Branch:** refactor/18-split-library-and-today

`TodayScreen.kt` has 425 lines and `LibraryScreen.kt` 390; about a quarter of each is previews. One commit per screen.
States: library with cards, filtered by deck, search without results; today with cards due and with nothing due. `docs/LIBRARY_CURRENT.md`, `docs/TODAY_CURRENT.md`.
Pattern to follow: the study screen split (`e4b075ad`, `newfeatures/study/`). Rules: `principles.md`, `kotlin-style.md`, `ui-components.md`. Row 2, layout only.

## Acceptance
- [x] Each screen file is the frame; the library list row and the today card stack and actions have files named after what the user sees; previews are in `LibraryScreenPreview.kt` and `TodayScreenPreview.kt`. No file in either package is over 300 lines.
- [x] `rg 'LibraryScreen|TodayScreen' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing.
- [x] Behavior and pixels are unchanged: same strings, sizes, tokens, semantics, order and animations. A literal becomes a token only when the value is equal.
- [x] Every state named above that the emulator can reach is captured on `main` before the first edit and again on the branch, as `.evidence/18-<state>-<shortsha>.png`; each pair is compared by pixels, and every difference is explained in the comments. States not reached are listed as not run.
- [x] No entry is added to `app/detekt-baseline.xml` or `config/file-length-baseline.txt`. After a rebase conflict in either, keep the deletions of both sides.
- [x] Existing tests keep their assertions. Defects found on the way are listed under `## Comments`, not fixed.
- [x] `docs/*_CURRENT.md` of the feature names the new files where it named the old one.
- [x] `scripts/check` green

## Comments

Two commits, one per screen. Layout only, no new logic, so no new tests; no test file changed.

**Evidence**, `emulator-5624` (hello-3), in `/Users/emm/AndroidStudioProjects/Hello-library/.evidence/`. Each state has `18-<state>-9bd1dd06.png` (app code of `main`) and `18-<state>-8a8716e0.png` (branch).

| State | Pixels, status bar left out | `uiautomator` tree |
|---|---|---|
| `library-cards` | identical | identical |
| `library-filtered-by-deck` | identical | identical |
| `library-no-results` | identical, see the cursor note | identical |
| `today-cards-due` | identical | identical |
| `today-nothing-due` | identical | identical |
| `today-new-cards-waiting` | identical | identical |

- Order: a first set of `main` captures was taken before the edits, but it was discarded because the script typed the query wrong and left a focus ring on Settings. The saved `main` captures come from an APK rebuilt from `9bd1dd06` after the edits, captured with the corrected script.
- Rebase: the branch was later rebased on ticket 16, which only adds changes in `newfeatures/capture/` and its baseline entries. The `library` and `today` packages are the same as in `8a8716e0`.
- Noise: the `main` build captured twice with the same script gave no difference in any state.
- Cursor: the first branch capture of `library-no-results` differed in a 5x48 px bar after the query, the blinking text cursor. In a burst of six frames of the branch build, four were identical to `main` and two differed only in that bar. The saved branch capture is one of the identical frames.
- The states came from a temporary database put in the app: a second deck, a failed card, and cards due today, tomorrow and in 3 days. The emulator's own database was restored afterwards and its checksum matches. Animations are back at 1.
- Not run: the empty library, the loading states and the "Preparing…" marker. The ticket does not name them; their code only moved.

**Changes beyond a move**
- `DueStack` is now `TodayCardStack`, because it also shows "Nothing due".
- In Library, spacing literals became tokens where the value is equal: 8, 12, 16, 20 and 24 dp. The other sizes keep their literals because no token has their value.
- `docs/SUGGEST_CURRENT.md` described the inside of `TodayScreen`, so it now names `TodayActions`.

**Defects found**: none.

**Reading order**
1. `library/LibraryScreen.kt`: the frame, top to bottom as the user sees it, and which state shows below the search.
2. `library/LibraryRow.kt`: one card in the list and its marker.
3. `library/LibraryScreenPreview.kt`: the previews and their sample cards.
4. `today/TodayScreen.kt`: the frame and the top bar.
5. `today/TodayCardStack.kt`: the three panels and their copy.
6. `today/TodayActions.kt`: the buttons for a ready session and for nothing due.
7. `today/TodayScreenPreview.kt`: the previews, moved unchanged.
8. `docs/LIBRARY_CURRENT.md`, `docs/TODAY_CURRENT.md`, `docs/SUGGEST_CURRENT.md`: the new file names.
