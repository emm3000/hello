# 09: Launcher: replace the mascot icon

Status: needs-triage
Device: emulator
Blocked by: None
**Branch:** feat/09-launcher-icon

The redesign removed the mascot, but `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` is still the smiling flame. The owner decides whether it stays or gets a new mark; `docs/DESIGN_BRIEF.md` asks for a mark that is not an illustration.

## Acceptance
- [ ] The owner has chosen the mark
- [ ] The launcher, round and themed icons show it on the emulator
- [ ] The Play Store icon matches
