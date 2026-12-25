# 39: Capture: a letter can be lost while typing fast

Status: done
Device: emulator
Blocked by: 28, 33
**Branch:** fix/39-letter-lost-while-typing

On the code before ticket 28, `adb shell input text serendipity` in Capture once left `srendipity`. One letter at a time was always complete. Seen once, with injected text, never with a real keyboard. Row 2. Load `mattpocock-skills:diagnosing-bugs`.
Hypothesis of the review, not demonstrated: the text travels through the ViewModel's `StateFlow` before it returns to `HInput`, so a fast second letter can be applied over an old value. Every screen with `HInput` works the same way.

## Acceptance
- [x] A loop types a whole word at least 50 times in Capture and reports how many came out wrong, so the rate is a number. It runs in about a minute, or in parts.
- [x] If it never fails, try New deck and Edit card once each, write the numbers down and close the ticket without code.
- [ ] If it fails, the comments name the cause with evidence, not only the hypothesis, and say whether a real keyboard or dictation can trigger it.
- [ ] A fix has one owner: `HInput` or the way a ViewModel publishes text, not a patch per screen. If it needs a different way to hold text in every screen, stop and report before writing it.
- [ ] After a fix the same loop gives zero failures, and a test covers the cause where one can reach it.
- [x] `scripts/check` green

## Comments

The letter loss did not reproduce, so the ticket closes without code. The three criteria left open apply only to a failure or a fix.

Measured on `hello-2`, on a debug build of `f5038d5e`, with `adb shell input text serendipity`. The text was read back from the `uiautomator` tree.

| Where | State of the field before each word | Words | With a letter lost |
|---|---|---|---|
| Capture | already holding text | 149 | 0 |
| Capture | empty | 43 | 0 |
| Capture | empty, screen just opened | 15 | 0 |
| Capture | empty, app process just started | 7 | 0 |
| New deck, name | empty | 20 | 0 |
| Edit card, word | empty | 20 | 0 |

Capture adds up to 214 words, 65 of them in an empty field. That is the closest case to `srendipity`, which lost the second letter, right after the field stopped being empty. Zero in 65 does not prove the defect is gone: a rate under about 4.5% could still hide there (95% confidence).

What this does not cover:

- The build from before ticket 28, where the loss was seen, was not measured. Whether that split changed anything is unknown.
- The hypothesis about the `StateFlow` is neither confirmed nor ruled out. Nothing was tried with a real keyboard or dictation.
- The Mac was busy during the runs (load average about 24 on 10 cores), but no extra load was added inside the emulator.

About the loop, for whoever repeats it:

- Focus the field first. Capture opens without focus, so 52 words typed before that never reached the field and are not counted.
- Ctrl+A and Delete through `input keycombination` often removed one character instead of the whole text. The words then joined, each with every letter in place. The cause was not investigated. Later runs cleared the field with `input keyevent 123 112 112 67 67 ...`.

The body of the loop, on the device; each run lasted under a minute:

```
input keyevent 123 112 112 67 67 67 67 67 67 67 67 67 67 67 67 67
input text serendipity
uiautomator dump /data/local/tmp/l.xml
grep -o 'text="[^"]*"[^>]*EditText[^>]*focused="true"' /data/local/tmp/l.xml
```

No test word stays in the app: nothing was saved, and Library still lists the same 6 cards.

Reading order: this ticket is the only file changed.
