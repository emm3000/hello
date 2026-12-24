# 19: Capture: keep Save above the keyboard

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/19-capture-save-above-keyboard

With the keyboard open, Save is hidden: `MainActivity` is edge to edge and `CaptureFrame` in `CaptureScreen.kt` pads only the system bars. `NewDeckScreen` already uses `imePadding()`.
Save must stay visible and tappable above the keyboard in both modes, and so must the focused field. With the keyboard closed the screen looks as it does today.
Read `docs/CAPTURE_CURRENT.md` §Screen and `.claude/rules/ui-components.md`. Row 2: one screen, no ViewModel change, no new copy.

Traps:
- The column between header and Save does not scroll. Manual mode with a recent list may not fit above the keyboard.
- `CaptureRecentRow` draws its highlight outside its bounds (`bleedHorizontally`); a new scroll container must not cut it.

## Acceptance
- [ ] The defect is captured on the base commit before the first edit: `.evidence/19-before-<state>-<shortsha>.png`, AI and manual mode, keyboard open.
- [ ] Keyboard open, AI mode: Save is fully visible, and tapping it saves the word without closing the keyboard first. The word field keeps the focus and the keyboard stays up.
- [ ] Keyboard open, manual mode: Save is fully visible and saves; the word, translation and meaning fields are each fully visible while focused.
- [ ] Both hold in English and Spanish, at font scale 1.0 and 1.3, with no recent captures and with at least three.
- [ ] An inline error (duplicate word, empty translation through the Send key) is visible with the keyboard open.
- [ ] Keyboard closed: empty, typed, manual and recent-list states match the base commit pixel by pixel, status bar left out.
- [ ] Evidence for each state above is in `.evidence/19-<state>-<shortsha>.png`; a state not reached is listed as not run.
- [ ] `rg 'import androidx.compose.ui.semantics.contentDescription' app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureDeckPicker.kt` prints nothing.
- [ ] `docs/CAPTURE_CURRENT.md` §Screen lists the "Saving to" picker between the header and the input row, names `CaptureDeckPicker.kt` and when it appears, and states what the keyboard does to the layout.
- [ ] `./gradlew :app:testDebugUnitTest --tests '*CaptureViewModelTest'` passes with its assertions unchanged.
- [ ] `scripts/check` green
