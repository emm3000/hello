# 28: Shared UI: make the text input readable

Status: done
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
- [x] `rg 'Input.kt' app/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: five detekt entries and one length entry leave, none is added.
- [x] `git diff --stat main -- app/src/main/kotlin/com/emm/hello/newfeatures` is empty.
- [x] Pixels and the `uiautomator` tree are the same before the first edit and on the branch, in `.evidence/28-<state>-<shortsha>.png`, for:
  - Capture (`Underline`): empty, word typed and focused, manual mode with the translation error.
  - New deck (`Outlined`): empty, and name plus a three-line description typed.
- [x] Every difference is explained in the comments; the caret blink is one. Edit card uses the same `Underline` variant and needs no capture.
- [x] `SharedControlsTest#input_exposes_label_error_and_min_touch_target` passes on the emulator.
- [x] Defects found on the way go under `## Comments`, not fixed.
- [x] `scripts/check` green

## Comments

No behavior change and no call site changed.

Reading order:

1. `app/src/main/kotlin/com/emm/hello/core/ui/FieldShell.kt`: `fieldVariantStyle` holds what `Outlined` and `Underline` look like. The container (border or line) joined padding, text style and placeholder color, so the one `when` is the whole answer.
2. `app/src/main/kotlin/com/emm/hello/core/ui/Input.kt`: `HInput` asks for that style and builds the field; `InputDecoration` draws the placeholder under the text. The previews did not change.
3. `app/detekt-baseline.xml` loses five entries and `config/file-length-baseline.txt` loses one.

`rg` found no caller, `androidTest` included, for the six parameters the ticket lists, nor for a seventh, `maxLines`. All seven are gone. `BasicTextField` gives `maxLines` the same default that `HInput` did.

The first criterion's `rg` still prints one line, `LongMethod:HTagInput.kt`, because the pattern `Input.kt` also matches that name. It was there before and belongs to another file. `rg '[:/]Input.kt'` prints nothing.

Evidence, before (`46089dd3`) and after (`74d252e6`), on `hello-1`:

- `/Users/emm/AndroidStudioProjects/Hello-input/.evidence/28-capture-empty-{46089dd3,74d252e6}.png`
- `/Users/emm/AndroidStudioProjects/Hello-input/.evidence/28-capture-word-{46089dd3,74d252e6}.png`
- `/Users/emm/AndroidStudioProjects/Hello-input/.evidence/28-capture-manual-error-{46089dd3,74d252e6}.png`
- `/Users/emm/AndroidStudioProjects/Hello-input/.evidence/28-newdeck-empty-{46089dd3,74d252e6}.png`
- `/Users/emm/AndroidStudioProjects/Hello-input/.evidence/28-newdeck-filled-{46089dd3,74d252e6}.png`

Five frames were taken per state and build. In every state a before frame and an after frame are identical pixel by pixel, keyboard included, and that pair is the one kept. The only difference between other frames is the caret blink, a box 5 px wide. The `uiautomator` trees, saved beside the images as `.xml`, are identical. The status bar was in demo mode to hold the clock still.

`SharedControlsTest#input_exposes_label_error_and_min_touch_target`: `OK (1 test)` with `am instrument` on `74d252e6`. `scripts/check` was green on the commit.

Found on the way, not fixed:

- Before the first edit, `adb shell input text serendipity` in Capture once left `srendipity`: a letter was lost when the whole word arrived at once. One letter at a time was always complete. The cause was not investigated, and it was not reproduced with a real keyboard.
- `FIELD_SHELL_PLACEHOLDER_ALPHA` in `FieldShell.kt` has no use.
- A disabled `Underline` field keeps its placeholder color, while a disabled `Outlined` one fades it.
- `HTagInputPreview` has no `@Preview` annotation, so it never renders.
