# 28: Shared UI: make the text input readable

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** refactor/28-split-text-input

`HInput` in `core/ui/Input.kt` fails three limits and `InputDecoration` two; the file has 302 lines. Row 3: a `core/ui` control used by Capture, Edit card, New deck and `HTagInput`.
Decisions:
- A parameter no caller passes leaves, with the code only it needs. Today: `leadingIcon`, `trailingIcon`, `rows`, `readOnly`, `visualTransformation`, `interactionSource`. Confirm each with `rg` first, `androidTest` included.
- What changes between `Outlined` and `Underline` (padding, text style, placeholder color) is one value chosen by one `when`, not three. It lives in `FieldShell.kt`, beside `HFieldVariant`.
- Previews stay in `Input.kt` (`ui-components.md` §Previews). `HInput` keeps its name, and no call site changes.

Trap: `connectedDebugAndroidTest` uninstalls the app, and with it the App Check token. Install both APKs with `adb install -r` and run the test with `am instrument`.

## Acceptance
- [ ] `rg 'Input.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: five detekt entries and one length entry leave, none is added.
- [ ] `git diff --stat main -- app/src/main/kotlin/com/emm/hello/newfeatures` is empty.
- [ ] Pixels and the `uiautomator` tree are the same before the first edit and on the branch, in `.evidence/28-<state>-<shortsha>.png`, for:
  - Capture (`Underline`): empty, word typed and focused, manual mode with the translation error.
  - New deck (`Outlined`): empty, and name plus a three-line description typed.
- [ ] Every difference is explained in the comments; the caret blink is one. Edit card uses the same `Underline` variant and needs no capture.
- [ ] `SharedControlsTest#input_exposes_label_error_and_min_touch_target` passes on the emulator.
- [ ] Defects found on the way go under `## Comments`, not fixed.
- [ ] `scripts/check` green
