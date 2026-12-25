# 29: Shared UI: shorten the five long controls

Status: done
Device: emulator
Blocked by: 28
**Branch:** refactor/29-shorten-shared-controls

`HAlert`, `HEmptyState`, `HSearchBar`, `HTagInput` and `TimeWheel` (`TimePicker.kt`) are over the function limit. Row 3: `core/ui` controls. One commit per control. Blocked by 28 because `HTagInput` draws `HInput`.
Decisions:
- Each function becomes named steps in its own file, previews included. `TimePicker.kt` has 295 lines, so `TimeWheel` and its helpers move to `TimeWheel.kt`, beside `WheelTime.kt`.
- A parameter no caller passes leaves instead of being extracted. Today: `footnote` in `HEmptyState` (its preview goes too) and `icon` in `HAlert`. Confirm with `rg` first.

Trap: `HAlert` is only used by `StartupErrorScreen` in `NewRoot.kt`, which a healthy install never shows. Capture its four variants from a throwaway `androidTest`, not committed. `connectedDebugAndroidTest` uninstalls the app: use `adb install -r` and `am instrument`.

## Acceptance
- [x] `rg 'Alert.kt|HEmptyState.kt|HSearchBar.kt|HTagInput.kt|TimePicker.kt' app/detekt-baseline.xml` prints nothing: five entries leave, none is added, and no file passes 300 lines.
- [x] `git diff --stat main -- app/src/main/kotlin/com/emm/hello/newfeatures` is empty.
- [x] Pixels are the same before the first edit and on the branch, in `.evidence/29-<state>-<shortsha>.png`, for:
  - Library: empty (underlined word, main button), search focused and typed, search without results (text button).
  - New deck: two tags added, one with a comma and one with Done; then one removed.
  - Settings: the reminder time dialog as it opens, and after moving both wheels.
  - `HAlert`: the four variants.
- [x] The `uiautomator` tree is the same in the Library, New deck and Settings states. In the time dialog each wheel keeps its label, value and range.
- [x] `HTagInputPreview` has its `@Preview` annotation, and the unused `FIELD_SHELL_PLACEHOLDER_ALPHA` leaves `FieldShell.kt`.
- [x] Every difference is explained in the comments; states not reached are listed as not run. Defects found go there too, not fixed.
- [x] `scripts/check` green

## Comments

No behavior change and no call site changed.

Reading order:

1. `app/src/main/kotlin/com/emm/hello/core/ui/Alert.kt`: `HAlert` draws the box; `AlertIcon` and `AlertText` draw what is inside.
2. `app/src/main/kotlin/com/emm/hello/core/ui/HEmptyState.kt`: `headlineWithUnderlinedAccent` leaves first when there is no word to underline.
3. `app/src/main/kotlin/com/emm/hello/core/ui/HSearchBar.kt`: `SearchTextField` holds the placeholder and the field; `animateFocusColor` serves the border and the icon.
4. `app/src/main/kotlin/com/emm/hello/core/ui/HTagInput.kt`: label, `RemovableTagChips`, `NewTagField`, supporting text. The text being typed now lives in `NewTagField`, the only step that uses it.
5. `app/src/main/kotlin/com/emm/hello/core/ui/TimeWheel.kt` (new): the wheel, with `TickAndReportCentredValue`, `adjustableWheelSemantics` and `WheelRow` as its steps. The functions below `WheelRow` moved unchanged.
6. `app/src/main/kotlin/com/emm/hello/core/ui/TimePicker.kt`: only loses code. It keeps the dialog and the pair of wheels.
7. `app/src/main/kotlin/com/emm/hello/core/ui/FieldShell.kt` loses `FIELD_SHELL_PLACEHOLDER_ALPHA`, and `app/detekt-baseline.xml` loses five entries.

Parameters that left, after `rg` found no caller (`androidTest` included): `icon` in `HAlert`; `footnote` in `HEmptyState`, with its preview; `enabled`, `readOnly`, `singleLine` and `keyboardOptions` in `HSearchBar`, whose fixed values are the old defaults; `enabled` in `HTagInput`, which only its preview passed.

Evidence on `hello-1`, before (`eb8f56a8`) and after (`69b48d4c`), in `/Users/emm/AndroidStudioProjects/Hello-controls/.evidence/`. Each name exists with both SHAs:

- `29-library-{empty,search-focused,search-typed,no-results,filters-cleared}-<sha>.png`
- `29-newdeck-{comma-tag,tag-typed,two-tags,tag-removed}-<sha>.png`
- `29-time-{open,moved}-<sha>.png`
- `29-alert-{default,destructive,warning,success,titleonly}-<sha>.png`
- `29-emptystate-{accent,absent,blank}-<sha>.png`

The `uiautomator` trees are beside the Library, New deck and time images as `.xml`, and all are identical. `29-wheel-tree-<sha>.txt` is identical too: it holds the label, value and range of each wheel as the dialog opens and after setting both through the accessibility action, plus the time that Save returns. The `HAlert`, `HEmptyState` and wheel evidence comes from throwaway instrumented tests, not committed.

Every `HAlert` and `HEmptyState` image is identical. For the screens, five frames were taken per state and build, and the pair kept has an identical app area. The differences outside that:

- The caret blink, a box 5 px wide, between frames that were not kept.
- The location icon in the status bar sits 11 px further left in most of the later captures. Demo mode does not hold it still.
- The edges of a few keyboard key labels in the three search states.

The untouched build, captured a second time in the search states, shows the last two differences against itself, so they come from the system and not from this change.

After the rebase, `git diff 69b48d4c <branch> -- app/` lists only what tickets landed on `main` meanwhile brought.

Not run:

- The underlined word in the Library. The app never draws it (first defect below), so it was captured from `HEmptyState` directly.
- `StartupErrorScreen` itself; its `HAlert` variant is one of the four captured.

Found on the way, not fixed:

- The empty Library reads "You have no" and stops. `HEmptyState` underlines the accent word only when the headline contains it, and `library_empty_headline` does not contain "cards yet.". Spanish has the same fault: "Todavía no tienes" without "tarjetas.". `HEmptyState` did the same before this ticket.
- `SharedControlsTest#warning_components_expose_warning_semantics` fails on an emulator in English, before and after: it expects "Advertencia". The other two tests of the class pass.
- After adding a tag with Done, focus jumps to the Close button of New deck, which shows its focus circle.
- No caller passes `confirmText` or `cancelText` to `HTimePickerDialog`. It is not one of the five long functions, so they stay.
