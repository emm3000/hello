# Current Decks

Last verified: 2026-12-24

## What it is for

A deck is a group of cards. The Decks screen lists the decks, and one form creates, renames and deletes them. Decks are optional, so they are managed in Settings, not on the daily path (ADR 0017). To see the cards of a deck, the user opens Library and taps the chip of that deck.

## Start here

- `NewDeckViewModel.kt`: the form, for a new deck and for an existing one (`DeckFormMode`).
- `SoftDeleteDeckUseCase.kt`: why the last deck stays.
- `DefaultDeckRepository.kt`: what a save and a delete write.

## Rules

- **The last deck cannot be deleted.** The form hides Delete, and `SoftDeleteDeckUseCase` refuses it too. Capture needs a deck to save a word.
- Deleting a deck deletes its cards and their examples with it, all with the same time. They leave Library and the next study sessions. The examples go first, because their query looks for cards that are still alive.
- That time is what the undo looks for, so a card deleted earlier does not come back with the deck. The app root offers the undo (`ARCHITECTURE.md` §Undo after a delete).
- An edit saves the name, the description and the tags as the form shows them, in one transaction. A tag taken out of one deck stays in the others.
- Tags are saved in lowercase, without spaces around them and without repeats.
- Decks is the only way into the Store (`STORE_CURRENT.md`).

## Failures

- **The name is blank**: Create and Save are disabled.
- **The deck cannot be read**: a message, and the form stays open and empty. Do not trust a save from it (see Limits).
- **The create, the save or the delete fails**: a message, and what the user typed stays in the form.

## Limits

- When reading the deck fails with an error, the form still lets the user type a name and save. That save also writes the empty description and removes the tags. If the deck was deleted meanwhile, the save is refused and nothing is erased.
- A tag is added with Enter or a comma. Text left in the tag field when the user taps Save is lost.
- No screen starts a study session for only one deck.
