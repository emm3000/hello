# 51: Study: a second tap on a grade skips a card

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/51-second-tap-on-a-grade

Found in ticket 48. `StudyViewModel.processReviewAnswer` does nothing to stop a second answer while the first is being saved. Two quick taps save two reviews of the same card, and then `showNextCard` runs twice, so the next card is dropped without being seen. The review history gets a repetition that never happened.
In the same function a failed save has no catch, so it closes the app.
The screen has a third fault: `StudyScreen.kt` stops the speech only when no word is revealed. When the next card asks English to Spanish, the word of the card before keeps playing over it, whichever direction that card had.
Row 2: one ViewModel rule, with a test that goes red first.

## Acceptance
- [ ] A second answer for a card whose first answer is being saved is ignored: one review, one card forward, one count
- [ ] The next card can be graded as soon as it shows
- [ ] A failed save keeps the card on screen, shows a message, counts nothing, and lets the user grade again
- [ ] The speech of a card stops when the next card shows, whatever the direction of either card
- [ ] A test for each of the first three, with a save that takes time; the comments quote the first one failing on the old code
- [ ] On `hello-2`: a session with two quick taps on a grade shows every card
- [ ] `docs/STUDY_CURRENT.md` matches; `scripts/check` green
