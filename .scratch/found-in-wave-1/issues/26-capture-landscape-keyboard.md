# 26: Capture: the focused field is hidden in landscape with the keyboard open

Status: ready-for-agent
Device: emulator
Blocked by: 25
**Branch:** fix/26-capture-landscape-keyboard

Ticket 22 captured it on `hello-1`: in landscape the keyboard starts at y 394 of 1080, the header and Save use all the height above it, and the scrolling block gets none, so the user cannot see what they type. Row 2. Blocked by 25, which also changes `capture`. Read `docs/CAPTURE_CURRENT.md` §Screen and the comments of ticket 22.
Proposed there, not built: when the window height is compact, put the header and Save inside the scrolling block.

## Acceptance
- [ ] Landscape at 1080x2400 with the keyboard open: the focused field is visible for the word, the translation and the meaning, and Save is reachable by scrolling or with the Send key.
- [ ] A rejected save in landscape brings the field and its error into view.
- [ ] Portrait does not change: a before and after capture of quick and manual mode, keyboard open and closed, has no difference besides the cursor blink.
- [ ] The rule that picks the layout reads the window height, not the orientation, and has a JVM test if it ends up outside the composable.
- [ ] The comments say whether other screens with a text field and a fixed bottom button have the same defect (New deck, Edit card), from a landscape look at each one; they are not fixed here.
- [ ] Evidence in `.evidence/26-<state>-<shortsha>.png`; the rotation is restored afterwards.
- [ ] `docs/CAPTURE_CURRENT.md` describes the final behavior; `scripts/check` green
