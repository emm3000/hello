# 42: Shared UI: the dialog icon is almost invisible

Status: done
Device: emulator
Blocked by: 30
**Branch:** fix/42-dialog-icon-almost-invisible

`HAlertDialog` (`core/ui/Dialog.kt`) draws its icon without a color, so Material uses `secondary`, which `Theme.kt` sets to `surfaceRaised`: `#E9E7E3` on `#FBFAF9`, about 1.2:1. It affects the delete deck dialog and the restore backup confirmation (`DataSection.kt`). Found by ticket 30. Row 3: a `core/ui` default.
Decision: the icon has the color of the dialog's title, `ink`. The confirm button already says that an action is dangerous.

## Acceptance
- [x] Both dialogs show the icon in `ink`; the comments give the measured contrast, at least 3:1.
- [x] The dialogs without an icon (delete card in Edit and in Card Detail, reminder time) do not change: same pixels before and after for one of them.
- [x] The comments list every other `Icon` in `core/ui` that takes Material's default color, and whether it can be seen. They are not fixed here.
- [x] Evidence in `.evidence/42-<state>-<shortsha>.png`; the restore dialog is dismissed, never confirmed.
- [x] `scripts/check` green

## Comments

Reading order:

1. `app/src/main/kotlin/com/emm/hello/core/ui/Dialog.kt`: `HAlertDialog` passes `iconContentColor = ink` to Material's `AlertDialog`, next to its container color.

Evidence, on `hello-3`, before (`f5038d5e`) and after (`6f85dab5`). The contrast is measured on the captured pixels, icon against dialog:

| Dialog | Icon before | Icon after | What changed inside the app |
|---|---|---|---|
| Delete deck | `#E9E7E3` on `#FBFAF9`, 1.18:1 | `#15141A` on `#FBFAF9`, 17.56:1 | the icon only |
| Restore backup | `#E9E7E3` on `#FBFAF9`, 1.18:1 | `#15141A` on `#FBFAF9`, 17.56:1 | the icon, and the commit SHA in the Build row behind the dialog |
| Delete card, in Card Detail (no icon) | none | none | nothing, same pixels |

- The system status bar (clock, signal) also differs in all three pairs. It is outside the app's content, in the top 47 px.
- The restore dialog was opened with a dummy 3 byte JSON file and dismissed with Cancel, never confirmed. The file was removed.
- The empty deck "Verbs" was created so that Delete shows, and deleted in the app afterwards. "First words" with its 8 cards is the only deck again.
- Not captured: delete card in Edit and the reminder time dialog. The first is the same `HAlertDialog` call without an icon, and the second is `HTimePickerDialog`, which this change does not touch.

Other `Icon` in `core/ui` that takes Material's default color:

- `Button.kt`, `ButtonContent`: the only one. It inherits the content color that `HButton` sets, the same as its label, so it can be seen. Contrast calculated from the tokens, not measured on a capture:
  - Primary: `onInk` on `ink`, 16.5:1; danger, `onInk` on `destructiveInk`, 5.9:1.
  - Secondary and Text on the page: `ink`, 16.5:1; danger, `destructiveInk`, 5.9:1.
  - Disabled: `inkFaint`, about 2.9:1, dim on purpose.
- `Alert.kt`, `HDropdownMenu.kt`, `HIconButton.kt`, `HSearchBar.kt` and `HTagChip.kt` pass their own `tint`.

Captures:

- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-delete-deck-f5038d5e.png`
- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-delete-deck-6f85dab5.png`
- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-restore-backup-f5038d5e.png`
- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-restore-backup-6f85dab5.png`
- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-delete-card-f5038d5e.png`
- `/Users/emm/AndroidStudioProjects/Hello-dialog/.evidence/42-delete-card-6f85dab5.png`
