# 40: Scripts: one before and after comparison of a screen

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** chore/40-shared-screen-comparison

Every peer of a screen ticket writes its own capture and comparison scripts, and has to find again that the caret blinks, the clock moves and `input text` can lose a letter. Row 3: `scripts/`.
Decision: two small scripts. `scripts/screen-capture <serial> <name>` saves the current screen of a `hello-*` emulator, several frames plus the `uiautomator` tree, in `.evidence/`. `scripts/screen-compare <before> <after>` says whether a pair of frames is identical and the trees are equal, and otherwise prints the box that differs. Driving the app to a state stays in the ticket's hands.

## Acceptance
- [ ] `screen-capture` refuses a serial that is not `emulator-5620`, `5622` or `5624`, holds the status bar still and restores it.
- [ ] `screen-compare` exits 0 on the same screen taken twice with a blinking caret, and 1 with the box when one text differs. The comments show both.
- [ ] It needs nothing that `scripts/setup` does not check for.
- [ ] `docs/agents/multi-session.md` §evidence names both scripts in two lines.
- [ ] `scripts/check` green
