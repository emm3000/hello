# Current Study

Last verified: 2026-12-24

## What it is for

It shows the cards due, one at a time. The user recalls the answer, reveals it, and says if they knew it. FSRS then decides when the card comes back.

## Start here

- `GetStudySessionUseCase.kt`: which cards are in the session, and in what order.
- `StudyViewModel.kt`: how a session loads, and how a grade is saved.
- `StudyStage.kt`: what the screen shows in each state.

## Rules

### Which cards

- Due reviews come first and new cards last. Each group is shuffled.
- Reviews are never limited. New cards are limited to 10, 20 or 30 a day (ADR 0013). The limit is read each time a session loads, so a change in Settings applies to the next one.
- A card uses up the limit on the day of its first review. The limit is one for all decks.
- "Study N more" loads a new session with up to 10 more new cards, however many were studied today. The tallies start again from zero. It can be used again while new cards are held back.
- N is the number of cards held back, 10 at most. The label must use that number, not the constant 10, or it promises cards that do not exist.
- One tap loads one session. A second tap on "Study N more" or Retry is ignored while the session loads, because two loads would fill the same queue.
- One flashcard is one card in the session and one grade (ADR 0004). The study cards the AI wrote for it are not used here.

### Which side is asked

- A card asks English to Spanish until it graduates. It graduates when FSRS puts it in review with a stability of 21 days or more. From its next session it asks Spanish to English, and it never goes back (ADR 0002).
- The Spanish side is the translation, or the meaning when there is no translation. Both faces read it from `cue`, so a card without a translation can still be asked.
- The speaker must not give the answer away. Its button appears only while the English word is visible, and the speech stops when no English word is visible any more or the next card shows. `revealsWordOn` decides what is visible.

### Grading

- "Forgot" is `AGAIN`, "Knew it" is `GOOD`, and a long press on "Knew it" is `EASY`. The two buttons look neutral on purpose (ADR 0003).
- No button gives `HARD`, but it must stay in `ReviewGrade`. The FSRS rating is the position in that list, so removing it would change what `GOOD` and `EASY` mean.
- One card takes one grade. `StudyViewModel` ignores an answer while another is being saved, and an answer for a card that is no longer on screen. The grade buttons send the card they were shown for, because they still take taps while they fade out.
- A grade is saved before the next card appears. The review and the new schedule are saved in one transaction. This is why leaving asks nothing (ADR 0014).
- The session ends when the last grade is saved. A session that loads with no cards shows the empty state, not the end screen.

## Failures

- **The session cannot be read**: an error screen with Retry. Retry loads the session the screen was opened with, including the extra cards Today asked for.
- **A grade cannot be saved**: a message says so and the card stays, so the user can grade it again. Nothing is counted, and the earlier grades are stored.
- **The phone has no usable English voice**: the speaker button is disabled, and nothing says why.

## Limits

- A second tap on a grade can land on "Show answer" of the next card, which takes the place of the buttons, and turn that card before the user tries to recall it.
- The buttons of the end screen move and still take taps while they fade out. A second tap on "Study N more" can land on "Add a word" and open it.
- If "Study N more" fails to load inside Study, Retry loads the first session again, not the extra cards.
- A forgotten card does not come back in the same session.
- `StudyRoute` accepts one deck, but no screen offers it.
- The usage pattern and the irregular forms are not shown.
- A card without a translation shows its meaning twice on the back.
- Nothing on screen says that a long press gives `EASY`.
