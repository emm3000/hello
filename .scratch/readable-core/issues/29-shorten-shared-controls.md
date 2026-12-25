# 29: Shared UI: shorten the five long controls

Status: ready-for-agent
Device: emulator
Blocked by: 28
**Branch:** refactor/29-shorten-shared-controls

`HAlert`, `HEmptyState`, `HSearchBar`, `HTagInput` and `TimeWheel` (`TimePicker.kt`) are over the function limit. Row 3: `core/ui` controls. One commit per control. Blocked by 28 because `HTagInput` draws `HInput`.
Decisions:
- Each function becomes named steps in its own file, previews included. `TimePicker.kt` has 295 lines, so `TimeWheel` and its helpers move to `TimeWheel.kt`, beside `WheelTime.kt`.
- A parameter no caller passes leaves instead of being extracted. Today: `footnote` in `HEmptyState` (its preview goes too) and `icon` in `HAlert`. Confirm with `rg` first.

Trap: `HAlert` is only used by `StartupErrorScreen` in `NewRoot.kt`, which a healthy install never shows. Capture its four variants from a throwaway `androidTest`, not committed. `connectedDebugAndroidTest` uninstalls the app: use `adb install -r` and `am instrument`.

## Acceptance
- [ ] `rg 'Alert.kt|HEmptyState.kt|HSearchBar.kt|HTagInput.kt|TimePicker.kt' app/detekt-baseline.xml` prints nothing: five entries leave, none is added, and no file passes 300 lines.
- [ ] `git diff --stat main -- app/src/main/kotlin/com/emm/hello/newfeatures` is empty.
- [ ] Pixels are the same before the first edit and on the branch, in `.evidence/29-<state>-<shortsha>.png`, for:
  - Library: empty (underlined word, main button), search focused and typed, search without results (text button).
  - New deck: two tags added, one with a comma and one with Done; then one removed.
  - Settings: the reminder time dialog as it opens, and after moving both wheels.
  - `HAlert`: the four variants.
- [ ] The `uiautomator` tree is the same in the Library, New deck and Settings states. In the time dialog each wheel keeps its label, value and range.
- [ ] `HTagInputPreview` has its `@Preview` annotation, and the unused `FIELD_SHELL_PLACEHOLDER_ALPHA` leaves `FieldShell.kt`.
- [ ] Every difference is explained in the comments; states not reached are listed as not run. Defects found go there too, not fixed.
- [ ] `scripts/check` green
