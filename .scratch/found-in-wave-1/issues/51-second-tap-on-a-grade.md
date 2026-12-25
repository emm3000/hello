# 51: Study: a second tap on a grade skips a card

Status: done
Device: emulator
Blocked by: None
**Branch:** fix/51-second-tap-on-a-grade

Found in ticket 48. `StudyViewModel.processReviewAnswer` does nothing to stop a second answer while the first is being saved. Two quick taps save two reviews of the same card, and then `showNextCard` runs twice, so the next card is dropped without being seen. The review history gets a repetition that never happened.
In the same function a failed save has no catch, so it closes the app.
The screen has a third fault: `StudyScreen.kt` stops the speech only when no word is revealed. When the next card asks English to Spanish, the word of the card before keeps playing over it, whichever direction that card had.
Row 2: one ViewModel rule, with a test that goes red first.

## Acceptance
- [x] A second answer for a card whose first answer is being saved is ignored: one review, one card forward, one count
- [x] The next card can be graded as soon as it shows
- [x] A failed save keeps the card on screen, shows a message, counts nothing, and lets the user grade again
- [x] The speech of a card stops when the next card shows, whatever the direction of either card
- [x] A test for each of the first three, with a save that takes time; the comments quote the first one failing on the old code
- [x] On `hello-2`: a session with two quick taps on a grade shows every card
- [x] `docs/STUDY_CURRENT.md` matches; `scripts/check` green

## Comments

### What was wrong

- `processReviewAnswer` started a save per tap. The second one graded the same card and moved forward again. The ViewModel now ignores an answer while another is being saved, and an answer for a card that is no longer on screen.
- A second path led to the same result. The grade buttons take taps while they fade out (160 ms), and they sent the card of the moment, which by then was the next one. The ViewModel could not tell that tap from a real one. The buttons now send the card they were shown for, so the ViewModel stays the only guard.
- The turned face was reset in an effect, one frame after the next card arrived. It now belongs to the card, so the next card always starts on its front.
- Two quick taps on "Study N more" or Retry had the same fault, found in the review: each tap started a load, and both filled the same queue. The ViewModel now ignores the second tap while a session loads, and a late tap on "Study N more" once its session is open.

### Tests

All in `StudyViewModelSlowStorageTest`, with saves and loads of 20 ms. It is a new file because detekt reported `StudyViewModelTest` as too large with them inside.

| Test | On the old ViewModel |
|---|---|
| `a second answer while the first is being saved is ignored` | red: `expected: 1 but was : 2` reviewed. Its first version compared the saved cards: `expected : [b] but was : [b, b]` |
| `a late answer for the card before is ignored` | red: `expected: 1 but was : 2`. Also red with only the saving flag |
| `a failed save keeps the card and counts nothing until the user grades it again` | red: `No value produced in 3s`, no message was sent. It also holds that the session analytics count each card once |
| `the next card can be graded as soon as it shows` | green, as expected: it holds that the guard lets go |
| `a second tap on study more while it loads is ignored` | red: two `ExtraNewCardsRequested` instead of one |
| `a late tap on study more keeps the session that just opened` | red: `expected to be false`, it was loading again |
| `a second tap on retry while it loads is ignored` | red: `expected : [a, b, c] but was : [b, c, c, a, b]` |

The speech and the card that the buttons send live in composables, so they have no unit test. The device runs below are their evidence.

### On `hello-2`

| Check | Old code | New code |
|---|---|---|
| Two quick taps on "Knew it" | 3 of 3 pairs saved the card twice; the position went 2, 4, 6, 8 | On `01a03e04`, a session of 6 with every grade tapped twice: positions 1 to 6, 6 reviewed, one review per card |
| Speech over the next card, with long words | "Stop pronunciation" stayed on over the next card when that card also showed its word | Stopped in the four pairs of directions |
| A save the database refuses | Not run on the device; the failing test covers it | On `9c924ba6`, four tries: the message shows, the card stays at 1 / 2, no review is stored. In an earlier build where only the first save failed, the second try moved to the next card |
| Two taps at once on "Study 4 more" | Not run on the device; the failing test covers it | On `02370039`: positions 1 to 4, 4 reviewed, one review per card |

The refused save came from a trigger on `ReviewEvent` that raises an abort, in a test copy of the database, with the unmodified app. The due cards, the long words and the extra new cards came from test copies too. The original database was put back and its checksum matches, so `hello-2` keeps the reviews of the first runs only.

Captures of `9c924ba6`, each with five frames and the `.xml` tree, in `/Users/emm/AndroidStudioProjects/Hello-study/.evidence/`:

- `51-save-failed-en-9c924ba6.f1.png` to `.f5.png`: the message in English.
- `51-save-failed-es-9c924ba6.f1.png` to `.f5.png`: the message in Spanish.
- `51-second-card-after-double-tap-9c924ba6.f1.png` to `.f5.png`: card 2 of 2 after a double tap on card 1. It shows its answer because of the first point below.

The layout did not change.

### Left for the owner

Both come from buttons that take taps while the dock changes.

1. After a double tap on a grade, the second tap can land on "Show answer" of the next card and turn it. No grade is given and no card is lost, but the user sees the answer early.
2. With about 100 ms between two taps on "Study N more", the second one lands on "Add a word", which slides under the finger while it fades out, and opens it. `main` does the same.

Both are in the Limits of `STUDY_CURRENT.md`.

### Reading order

1. `StudyViewModel.kt`: the rule, in `processReviewAnswer`; the failed save, in `saveAnswer`; one load per tap, in `retryLoad` and `studyMore`.
2. `StudyViewModelSlowStorageTest.kt`: the seven cases.
3. `StudyActionDock.kt`: the buttons keep the card they were shown for.
4. `StudyScreen.kt`: the face belongs to the card, and the speech stops with each new card.
5. `StudyRoute.kt` and `StudyUiEffect.kt`: the message.
6. `strings.xml`, in both languages: one text.
7. `docs/STUDY_CURRENT.md`: the rule, the failure and the limits.
