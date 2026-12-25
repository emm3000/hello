# 26: Capture: the focused field is hidden in landscape with the keyboard open

Status: done
Device: emulator
Blocked by: 25
**Branch:** fix/26-capture-landscape-keyboard

Ticket 22 captured it on `hello-1`: in landscape the keyboard starts at y 394 of 1080, the header and Save use all the height above it, and the scrolling block gets none, so the user cannot see what they type. Row 2. Blocked by 25, which also changes `capture`. Read `docs/CAPTURE_CURRENT.md` §Screen and the comments of ticket 22.
Proposed there, not built: when the window height is compact, put the header and Save inside the scrolling block.

## Acceptance
- [x] Landscape at 1080x2400 with the keyboard open: the focused field is visible for the word, the translation and the meaning, and Save is reachable by scrolling or with the Send key.
- [x] A rejected save in landscape brings the field and its error into view.
- [x] Portrait does not change: a before and after capture of quick and manual mode, keyboard open and closed, has no difference besides the cursor blink.
- [x] The rule that picks the layout reads the window height, not the orientation, and has a JVM test if it ends up outside the composable.
- [x] The comments say whether other screens with a text field and a fixed bottom button have the same defect (New deck, Edit card), from a landscape look at each one; they are not fixed here.
- [x] Evidence in `.evidence/26-<state>-<shortsha>.png`; the rotation is restored afterwards.
- [x] `docs/CAPTURE_CURRENT.md` describes the final behavior; `scripts/check` green

## Comments

Built as proposed: when the window is shorter than 480 dp, the header, the "Saving to" picker and Save scroll together with the fields. 480 dp is the limit Android uses for a compact height. The rule is one comparison of the window height inside `CaptureContent`, so it has no JVM test.

Checks on `hello-1` (`emulator-5620`, 1080x2400, font scale 1.0, airplane mode), before on `9dc417de` and after on `5499342f`. In landscape the keyboard starts at y 394 and the visible part of the scroll is y 84 to 331.

- Word, translation and meaning: each focused field is whole above the keyboard (y 163 to 331).
- Save: reached by scrolling with the keyboard open, and tapping it there submits. The Send key submits from the meaning field.
- Rejected saves: an empty translation shows its field and error whole (error at y 292 to 331; the label above the field is cut). A duplicate word sent from the meaning field, or with the scrolled Save, brings the word field and its error into view.
- Portrait, quick and manual mode, keyboard open and closed: the four pairs were compared pixel by pixel below the status bar. Three are identical. Quick mode with the keyboard open differs only at y 2098 to 2154, inside the keyboard, which starts at y 1517; the app's own area is identical.
- Rotation and airplane mode are back to their initial values.

Not run: the "Saving to" picker in landscape (the emulator has one deck of its own), the snackbar in landscape, and other font scales.

Other screens in landscape with the keyboard open, looked at and not fixed. Neither has a fixed bottom button; the action is in the top bar:

- New deck: does not have the defect. The scrolling block keeps y 210 to 394, and the text being typed is visible with Create above it.
- Edit card: a milder form. The top bar and the bottom padding leave y 210 to 331 for a field 168 px tall, so the word is readable but its lower edge and the underline are cut.

Evidence:

- `/Users/emm/AndroidStudioProjects/Hello-landscape/.evidence/26-{before,after}-portrait-{quick,manual}-{closed,open}-{9dc417de,5499342f}.png` (`before` with `9dc417de`, `after` with `5499342f`)
- `/Users/emm/AndroidStudioProjects/Hello-landscape/.evidence/26-before-landscape-word-9dc417de.png`
- `/Users/emm/AndroidStudioProjects/Hello-landscape/.evidence/26-landscape-{word,translation,meaning,save-scrolled}-5499342f.png`
- `/Users/emm/AndroidStudioProjects/Hello-landscape/.evidence/26-landscape-{rejected-translation,rejected-word}-5499342f.png`
- `/Users/emm/AndroidStudioProjects/Hello-landscape/.evidence/26-other-{edit-card,new-deck}-landscape-5499342f.png`

Reading order:

1. `CaptureScreen.kt`: `CaptureContent` decides whether the header and Save stay fixed or scroll; `CaptureTop` groups the header and the deck picker; `CaptureInputsAndRecents` is the old scrolling block without its own scroll.
2. `docs/CAPTURE_CURRENT.md`: the short-window layout in §Screen.
