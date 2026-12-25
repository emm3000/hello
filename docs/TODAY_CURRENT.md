# Current Today

Last verified: 2026-12-24

## What it is for

The home screen. It says if there are cards to study now, and one tap starts the session. It has no list and no search: the cards are in Library, and the decks are managed from Settings.

## Start here

- `GetDashboardStatsUseCase.kt`: where every number comes from.
- `TodayUiState.kt`: what the screen works out from those numbers.
- `TodayActions.kt`: which buttons appear in each case.

## Rules

### The count

- The count is the reviews due now plus the new cards still allowed today (ADR 0013). Study applies the same `NewCardBudget`, so the session has as many cards as Today says, unless a card changes or comes due in between, or midnight passes and the daily limit starts again.
- The count covers every deck, so Start always opens the session of all decks.
- A day is a calendar day in the phone's time zone, for the limit, the ring and the streak.

### With nothing due

- If the limit held new cards back, "Study N more" appears. N is the number of cards held back, 10 at most. The request for more travels in `StudyRoute`, so the session opens with those cards already in it.
- The text above the buttons shows that same number, 10 at most, even when more new cards wait. If none wait, it says when the next review is, and how many cards are due that day.
- Only one button is the main one: "Study N more" when it appears, and "Get new words" when it does not.

### Ring and day

- The ring is the cards studied today, out of those plus the cards still due.
- "Day N" is the streak: the days in a row with at least one review. Before the first review of the day, it already counts today.
- The streak is not lost until a whole day passes without a review.
- The count of due cards is text, never the button. `DESIGN_BRIEF.md` §Today says why.

## Failures

- If the numbers cannot be read, nothing handles the error and the app closes.

## Limits

- The numbers are read when the screen opens, and again when the user comes back from another screen. If the app stays open on Today, they do not change, even after midnight.
- "Study N more" does not appear while something is due. The end of the session offers it.
- A library with no cards has no screen of its own. It says "Nothing due" and "Nothing scheduled yet".
