# 19: Capture: keep Save above the keyboard

Status: done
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
- [x] The defect is captured on the base commit before the first edit: `.evidence/19-before-<state>-<shortsha>.png`, AI and manual mode, keyboard open.
- [x] Keyboard open, AI mode: Save is fully visible, and tapping it saves the word without closing the keyboard first. The word field keeps the focus and the keyboard stays up.
- [x] Keyboard open, manual mode: Save is fully visible and saves; the word, translation and meaning fields are each fully visible while focused.
- [x] Both hold in English and Spanish, at font scale 1.0 and 1.3, with no recent captures and with at least three.
- [x] An inline error (duplicate word, empty translation through the Send key) is visible with the keyboard open.
- [x] Keyboard closed: empty, typed, manual and recent-list states match the base commit pixel by pixel, status bar left out.
- [x] Evidence for each state above is in `.evidence/19-<state>-<shortsha>.png`; a state not reached is listed as not run.
- [x] `rg 'import androidx.compose.ui.semantics.contentDescription' app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureDeckPicker.kt` prints nothing.
- [x] `docs/CAPTURE_CURRENT.md` §Screen lists the "Saving to" picker between the header and the input row, names `CaptureDeckPicker.kt` and when it appears, and states what the keyboard does to the layout.
- [x] `./gradlew :app:testDebugUnitTest --tests '*CaptureViewModelTest'` passes with its assertions unchanged.
- [x] `scripts/check` green

## Comments

The frame now ends at the top of the keyboard, and the block between the header and Save scrolls when it does not fit.

One addition beyond padding and scroll: a duplicate word saved from the meaning field showed its error off-screen on a short display. The word field now takes focus when its error appears, as the translation field already did, and both are scrolled into view with the error text. With the keyboard closed, such a duplicate therefore opens the keyboard on the word field.

Checks on `hello-1` (`emulator-5620`), device offline so no AI call was made:

- Before, on `7eaa69bf`: Save at y 2116-2274, keyboard from y 1517.
- Keyboard open, on `78a3f961`: 52 of 52 states pass, in English and Spanish at 1.0 and 1.3. Each one checks that the keyboard is up, Save is whole and above it, and the expected field has focus and is whole; error states also check the error text.
- Keyboard closed: 8 of 8 states match the base commit pixel by pixel below the status bar. Empty, typed and manual at 1.0 and 1.3 (English); recent list in both modes at 1.0 (English).
- `./gradlew :app:testDebugUnitTest --tests '*CaptureViewModelTest'`: green, test file unchanged.

Evidence, `<cfg>` being `en-1.0`, `en-1.3`, `es-1.0` or `es-1.3`:

- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-before-{ai,ai-typed,manual}-keyboard-7eaa69bf.png`
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-{ai-typed,ai-saved,ai-typed-3recents,ai-duplicate}-<cfg>-78a3f961.png`
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-{manual-word,manual-translation,manual-meaning,manual-empty-translation,manual-saved,manual-word-3recents,manual-translation-3recents,manual-meaning-3recents,manual-duplicate}-<cfg>-78a3f961.png`
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-closed-{empty-1.0,empty-1.3,typed-1.0,typed-1.3,manual-1.0,manual-1.3,recentai-1.0,recentmanual-1.0}-{7eaa69bf,78a3f961}.png`
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-manual-3recents-scrolled-es-1.3-78a3f961.png`: the recent rows scroll above Save
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-ai-highlight-en-1.0-78a3f961.png`: the highlight is not cut
- `/Users/emm/AndroidStudioProjects/Hello-keyboard/.evidence/19-manual-{empty-translation,duplicate}-short-display-es-1.3-78a3f961.png`: 1080x1920, where the block overflows

Not run: the "Saving to" picker with the keyboard open (the emulator has one deck of its own).

Known limit, unchanged by this ticket: the snackbar (dictation and generic save errors) is still anchored to the bottom of the screen, behind the keyboard.

Reading order:

1. `CaptureScreen.kt`: the frame stops at the keyboard and the middle block scrolls.
2. `CaptureFieldError.kt`: new; focuses and reveals the field whose error appears.
3. `CaptureWordField.kt`: uses it for the duplicate word.
4. `CaptureManualMode.kt`: uses it for the empty translation.
5. `CaptureDeckPicker.kt`: unused import removed.
6. `docs/CAPTURE_CURRENT.md`: the picker and the keyboard layout in §Screen.
