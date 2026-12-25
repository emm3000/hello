# Current Store

Last verified: 2026-12-24

## What it is for

The Store offers decks we wrote by hand. The user installs one and studies it like any other. The decks are part of the app (`BundledCuratedDeckCatalog`), so nothing is downloaded. It opens from the Decks screen.

## Start here

- `InstallCuratedDeckUseCase.kt`: what is checked before anything is saved.
- `DefaultCuratedDeckRepository.kt`: the transaction that saves a deck.
- `BundledCuratedDeckCatalog.kt`: the decks and their order.

## Rules

### The catalog

- The order of the catalog is a study ladder: from basic calls (A1-A2) to interviews, with the Spanish traps last. A new deck takes its place in the ladder.
- An installed deck has the id `curated-<id>`. The Store finds it by that id, and Capture and Suggest use it to leave Store decks out while the user has a deck of their own (`CAPTURE_CURRENT.md` §Which deck). Changing the id of a deck in the catalog makes it a different deck for a user who has it.

### Installing

- **An install is all or nothing** (ADR 0018). Every note first passes the same checks as a note from the AI. Then the deck, its tags, its cards and their examples are saved in one transaction.
- Leaving the Store cancels an install that is running. The transaction does not notice this alone, so it checks before each card, and then saves nothing. An install that has passed its last card is saved whole.
- **A deck that is already there is left as it is.** So a card the user deleted does not come back.
- After the user deletes an installed deck, the Store offers it again. **Installing it again starts from zero**: the old cards, the user's changes to them and their study history are gone for good.
- Each card is saved with a time one millisecond after the one before. Library sorts by that time, so it shows the deck in the order of the catalog, last note first.

### Opening

- "Open deck" opens Library with that deck chosen.

## Failures

- **The install fails**, for example because a note is not valid: a message, no deck and no card. The Store offers Install again.

## Limits

- A deck that an old version installed only in part stays short. The way out is to delete it in Decks and install it again.
- The progress shows on one deck only. If the user starts a second install while the first one runs, it moves to the second deck. The first install to end then clears it, although the other one is still running.
