# 42: Shared UI: the dialog icon is almost invisible

Status: ready-for-agent
Device: emulator
Blocked by: 30
**Branch:** fix/42-dialog-icon-almost-invisible

`HAlertDialog` (`core/ui/Dialog.kt`) draws its icon without a color, so Material uses `secondary`, which `Theme.kt` sets to `surfaceRaised`: `#E9E7E3` on `#FBFAF9`, about 1.2:1. It affects the delete deck dialog and the restore backup confirmation (`DataSection.kt`). Found by ticket 30. Row 3: a `core/ui` default.
Decision: the icon has the color of the dialog's title, `ink`. The confirm button already says that an action is dangerous.

## Acceptance
- [ ] Both dialogs show the icon in `ink`; the comments give the measured contrast, at least 3:1.
- [ ] The dialogs without an icon (delete card in Edit and in Card Detail, reminder time) do not change: same pixels before and after for one of them.
- [ ] The comments list every other `Icon` in `core/ui` that takes Material's default color, and whether it can be seen. They are not fixed here.
- [ ] Evidence in `.evidence/42-<state>-<shortsha>.png`; the restore dialog is dismissed, never confirmed.
- [ ] `scripts/check` green
