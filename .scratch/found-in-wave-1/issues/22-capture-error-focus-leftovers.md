# 22: Capture: leftovers of the error focus

Status: ready-for-agent
Device: emulator
Blocked by: 21
**Branch:** fix/22-capture-error-focus-leftovers

The review of ticket 19 found four small gaps around `FocusFieldOnError` in `newfeatures/capture/`. Row 2. Read `docs/CAPTURE_CURRENT.md` §Screen.

## Acceptance
- [ ] Returning to Capture with an error already on screen (save a duplicate, open a recent card, go Back) does not move the focus or open the keyboard.
- [ ] Saving the same duplicate twice from the meaning field on a short display (1080x1920) brings the error back into view both times.
- [ ] Landscape with the keyboard open: the focused field and Save are usable, or the comments show what is cut and propose one fix without applying it. The defect is an estimate from the code, so capture it first.
- [ ] The file that holds `FocusFieldOnError` is named after it.
- [ ] A rule that ends up outside the composable has a JVM test; pure wiring needs none.
- [ ] Evidence in `.evidence/22-<state>-<shortsha>.png`; the display size and rotation are restored afterwards.
- [ ] `docs/CAPTURE_CURRENT.md` describes the final behavior; `scripts/check` green
