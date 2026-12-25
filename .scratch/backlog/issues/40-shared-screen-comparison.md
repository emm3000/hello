# 40: Scripts: one before and after comparison of a screen

Status: done
Device: emulator
Blocked by: None
**Branch:** chore/40-shared-screen-comparison

Every peer of a screen ticket writes its own capture and comparison scripts, and has to find again that the caret blinks, the clock moves and `input text` can lose a letter. Row 3: `scripts/`.
Decision: two small scripts. `scripts/screen-capture <serial> <name>` saves the current screen of a `hello-*` emulator, several frames plus the `uiautomator` tree, in `.evidence/`. `scripts/screen-compare <before> <after>` says whether a pair of frames is identical and the trees are equal, and otherwise prints the box that differs. Driving the app to a state stays in the ticket's hands.

## Acceptance
- [x] `screen-capture` refuses a serial that is not `emulator-5620`, `5622` or `5624`, holds the status bar still and restores it.
- [x] `screen-compare` exits 0 on the same screen taken twice with a blinking caret, and 1 with the box when one text differs. The comments show both.
- [x] It needs nothing that `scripts/setup` does not check for.
- [x] `docs/agents/multi-session.md` §evidence names both scripts in two lines.
- [x] `scripts/check` green

## Comments

Checked on `hello-2` (`emulator-5622`), on the Add a word screen.

Same screen taken twice with a blinking caret (the five frames of each capture hold two different images, one per caret phase):

```
$ scripts/screen-compare 40-word-a 40-word-b
frames: one pair is identical
tree: equal
exit=0
```

One text differs, `words` against `word`. The box 53x59 is the letter `s`; the taller ones add the caret:

```
$ scripts/screen-compare 40-plain-words 40-plain-word
frames: every pair differs, in these boxes (width x height + left + top):
53x126+328+347
53x59+328+388
61x126+328+347
tree: differs, see: diff <worktree>/.evidence/40-plain-words.xml <worktree>/.evidence/40-plain-word.xml
exit=1
```

Refusals of `screen-capture`:

```
usage: scripts/screen-capture <serial> <name>                                      exit=64
serial must be emulator-5620, emulator-5622 or emulator-5624: emulator-5554        exit=64
name takes letters, digits, - and _: a/b                                           exit=64
emulator-5624 is not running: scripts/host scripts/emulator <slot>                 exit=69
uiautomator gave no tree: ERROR: could not get idle state.                         exit=1
```

The last one came from a stand-in `adb` that fails the dump. An older tree under the same name was gone afterwards, so it cannot read as a pass.

Refusals of `screen-compare`:

```
usage: scripts/screen-compare <before> <after>, two names given to scripts/screen-capture   exit=64
missing <worktree>/.evidence/nope.f1.png: run scripts/screen-capture                        exit=66
magick is missing: run scripts/setup                                                        exit=69
```

Status bar: `sysui_demo_allowed` read 1 during a capture and its earlier value (`null` and `0` both tried) after a normal end, the failed dump, SIGINT (exit 130), SIGTERM and SIGHUP. Screenshots after the failure and each signal showed the real clock and signal again.

`scripts/setup` now checks for ImageMagick (`magick`), which prints the box. It was already on this machine, so the install line itself was not run. Beyond that the scripts use only macOS tools and `adb`, which every device script here needs.

Frames in `/Users/emm/AndroidStudioProjects/Hello-screens/.evidence/`: `40-word-a`, `40-word-b`, `40-plain-words`, `40-plain-word`, each as `.f1.png` to `.f5.png` and `.xml`.

After the review, the failures were run again on `hello-2` with a stand-in `adb` that breaks one command.

1. A failed screencap (`screencap -p -d 999`) stops the capture. The bad frame stays, but without a tree `screen-compare` refuses it:

```
screencap gave no whole PNG: Failed to take take screenshot. Display Id '999' is not valid.Capturing failed.   exit=1
```

2. A failed status bar command, over a good capture with the same name. The old files are gone, so the comparison refuses:

```
adb failed on emulator-5622: shell am broadcast -a com.android.systemui.demo -e command enter   exit=1
$ scripts/screen-compare 40-plain-word 40-fix
missing <worktree>/.evidence/40-fix.f1.png: run scripts/screen-capture                          exit=66
```

3. The same name twice:

```
before and after are the same capture: 40-plain-word   exit=64
```

4. A failed `exit` broadcast still restores the setting. The bar itself still showed 12:00 until the next normal capture, and the message says why. The frames are good, so the capture exits 0:

```
adb failed on emulator-5622: shell am broadcast -a com.android.systemui.demo -e command exit   exit=0
sysui_demo_allowed=0, as before the capture
```

5. No change in `screen-compare` for a frame ImageMagick cannot read: a capture only completes when every frame ends as a PNG does, so it no longer saves such a set.

The caret and `words` against `word` comparisons gave the same output and exit codes as above.

Reading order:

1. `scripts/screen-capture`: holds the status bar still, saves five frames and the tree, restores the status bar.
2. `scripts/screen-compare`: looks for one identical pair and equal trees, or prints the boxes that differ.
3. `scripts/setup`: one line for ImageMagick.
4. `docs/agents/multi-session.md` §Evidence: two lines that name the scripts.
