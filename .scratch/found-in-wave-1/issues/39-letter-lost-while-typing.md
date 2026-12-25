# 39: Capture: a letter can be lost while typing fast

Status: ready-for-agent
Device: emulator
Blocked by: 28, 33
**Branch:** fix/39-letter-lost-while-typing

On the code before ticket 28, `adb shell input text serendipity` in Capture once left `srendipity`. One letter at a time was always complete. Seen once, with injected text, never with a real keyboard. Row 2. Load `mattpocock-skills:diagnosing-bugs`.
Hypothesis of the review, not demonstrated: the text travels through the ViewModel's `StateFlow` before it returns to `HInput`, so a fast second letter can be applied over an old value. Every screen with `HInput` works the same way.

## Acceptance
- [ ] A loop types a whole word at least 50 times in Capture and reports how many came out wrong, so the rate is a number. It runs in about a minute, or in parts.
- [ ] If it never fails, try New deck and Edit card once each, write the numbers down and close the ticket without code.
- [ ] If it fails, the comments name the cause with evidence, not only the hypothesis, and say whether a real keyboard or dictation can trigger it.
- [ ] A fix has one owner: `HInput` or the way a ViewModel publishes text, not a patch per screen. If it needs a different way to hold text in every screen, stop and report before writing it.
- [ ] After a fix the same loop gives zero failures, and a test covers the cause where one can reach it.
- [ ] `scripts/check` green
