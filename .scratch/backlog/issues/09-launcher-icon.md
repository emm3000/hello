# 09: Launcher: replace the mascot icon

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** feat/09-launcher-icon

The owner chose the mark `card-a-dark` on 2026-10-05: a light card on ink. GitHub issue #36 holds the full specification, and #37 covers the Play Store graphics that follow.
The source is `docs/design/launcher-mark/sources/card-a-dark.svg` in PR #39, which is not on `main`. Read `docs/DESIGN_BRIEF.md` and `app/src/main/res/mipmap-anydpi/`.

## Acceptance
- [ ] The acceptance criteria of #36 hold
- [ ] The launcher, round and themed icons show the new mark on the emulator
- [ ] `docs/DESIGN_BRIEF.md` no longer says that the launcher shows the mascot
- [ ] `scripts/check` green
