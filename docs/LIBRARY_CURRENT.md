# Current Library

Last verified: 2026-12-24

## What it is for

Library lists every card that is not deleted, newest first, and searches the text of the cards. It is a screen to browse, so it is the densest one of the app (`DESIGN_BRIEF.md`). It opens from Today, and from "Open deck" in the Store with that deck already chosen.

## Start here

- `SearchLibraryUseCase.kt`: which cards match.
- `LibraryViewModel.kt`: how the search text and the chosen deck reach the search.
- `LibraryUiState.kt`: when the screen is empty, when it has no results, and what "due today" means.

## Rules

### Search

- The search looks in the word, the translation and the meaning. It ignores accents and capital letters on both sides, so `cafe` finds `café` and `CAFÉ` finds it too.
- It runs in `:domain`, not in SQL (ADR 0005).
- The chosen deck and the text work together: a card must pass both. The order of the list does not change.
- While a deck is chosen, the "All" chip clears the deck and the search text. With no deck chosen, a tap on it does nothing.
- The deck chips appear only when there is more than one deck.

### Rows

- A card that is not `ENRICHED` shows its status in place of its next review. The row says only "Failed"; the cause is in Card Detail.
- "due today" compares calendar days in the phone's time zone, and also covers a late card. A card due later today already says it, but Study shows it only when its time comes.

### Changes made elsewhere

- The list follows the database, so a card that is edited, deleted or restored changes here too.
- Library takes no part in the undo of a delete. The app root owns it (`ARCHITECTURE.md` §Undo after a delete).

## Failures

- **No card matches**: "No results", with a button that clears the text and the deck.
- **There are no cards**: "You have no cards yet.", with a button that opens Capture.

The screen chooses between the two by the filters alone; it does not count the cards. So a search in an empty Library says "No results".

## Limits

- After the filters are cleared on "No results", the screen can say "You have no cards yet." for a moment, until the new search answers.
- "due today" and "in N days" are worked out when the list is loaded. If the screen stays open past midnight, they are old until the list changes.
- The rows do not show the deck of the card.
