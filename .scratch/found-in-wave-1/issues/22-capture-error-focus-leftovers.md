# 22: Capture: leftovers of the error focus

Status: done
Device: emulator
Blocked by: 21
**Branch:** fix/22-capture-error-focus-leftovers

The review of ticket 19 found four small gaps around `FocusFieldOnError` in `newfeatures/capture/`. Row 2. Read `docs/CAPTURE_CURRENT.md` §Screen.

## Acceptance
- [x] Returning to Capture with an error already on screen (save a duplicate, open a recent card, go Back) does not move the focus or open the keyboard.
- [x] Saving the same duplicate twice from the meaning field on a short display (1080x1920) brings the error back into view both times.
- [x] Landscape with the keyboard open: the focused field and Save are usable, or the comments show what is cut and propose one fix without applying it. The defect is an estimate from the code, so capture it first.
- [x] The file that holds `FocusFieldOnError` is named after it.
- [x] A rule that ends up outside the composable has a JVM test; pure wiring needs none.
- [x] Evidence in `.evidence/22-<state>-<shortsha>.png`; the display size and rotation are restored afterwards.
- [x] `docs/CAPTURE_CURRENT.md` describes the final behavior; `scripts/check` green

## Comments

The focus used to follow the error being on screen: composing the screen again moved it, and saving the same duplicate again did not. It now follows a count of rejected saves kept in the state, one per field.

Tests in `CaptureViewModelTest`:

- `saving the same duplicate twice counts two word rejections`, written before the fix: failed with `expected: 2 but was : 0`.
- `submitting twice without a translation counts two translation rejections`, added after the review: with the increment removed from `withTranslationRejected()` it failed with `expected: 2 but was : 0`, the only failure of 40 tests.

Checks on `hello-1` (`emulator-5620`, airplane mode), before on `5d17bd46` and after on `b7d2dcc0`:

- Return from Card Detail with the duplicate error showing, having left with the word field focused and the keyboard closed. Before: the keyboard opens and the word field takes the focus. After: the keyboard stays closed and no field is focused.
- Same duplicate saved twice from the meaning field at 1080x1920. Before: the second save leaves the error off-screen and the focus in the meaning field. After: both saves bring the error into view and focus the word field.
- Empty translation sent twice from the meaning field, at the normal size, after only: the translation field takes the focus both times. No capture.
- Display size, rotation and airplane mode are back to their initial values.

Landscape with the keyboard open is broken, and this ticket does not fix it. The keyboard starts at y 394 of 1080; the header and Save use all the height above it, so the scrolling block gets none. Save is whole and enabled, but the focused field is completely hidden.
Proposed fix: when the window height is compact, put the header and Save inside the scrolling block. That leaves about 247 px above the keyboard for a 168 px field; Save is then reached by scrolling or with the Send key. This is an estimate, not built.

Evidence:

- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-before-returned-with-error-5d17bd46.png`
- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-before-duplicate-save-{1,2}-short-display-5d17bd46.png`
- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-before-landscape-word-5d17bd46.png`
- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-after-returned-with-error-b7d2dcc0.png`
- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-after-duplicate-save-{1,2}-short-display-b7d2dcc0.png`
- `/Users/emm/AndroidStudioProjects/Hello-capture/.evidence/22-after-landscape-word-b7d2dcc0.png`

Reading order:

1. `FocusFieldOnError.kt`: renamed from `CaptureFieldError.kt`; moves the focus when the count changes.
2. `CaptureUiState.kt`: the two counts.
3. `CaptureViewModel.kt`: raises a count together with its error.
4. `CaptureWordField.kt` and `CaptureManualMode.kt`: pass their count.
5. `CaptureViewModelTest.kt`: the two new tests; the duplicate-word exception five tests repeated is now one value, which keeps the class under the detekt limit.
6. `docs/CAPTURE_CURRENT.md`: the counts in §State, the focus and landscape in §Screen.
