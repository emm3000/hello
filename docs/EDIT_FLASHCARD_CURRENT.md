# Current Edit Flashcard

Last verified: 2026-12-24

## What it is for

The user corrects a saved card: the word, the meaning, the translation, the first example with its translation, the part of speech and the phonetics. The user can also delete the card. It opens from Card Detail.

## Start here

- `EditFlashcardViewModel.kt`: which fields a save sends.
- `DefaultFlashcardRepository.kt`, `update`: how they are stored, and when the card becomes complete.
- `EditFlashcardSaveTest.kt`: each case below as a test on a real database.

## Rules

### What a save writes

- **A save writes only the fields the user changed since the form opened** (ADR 0016). The others stay as they are stored at that moment, so a form left open while the AI finishes keeps what the AI wrote in them.
- A field the user cleared is a change, and it is saved blank. Only the word cannot be blank.
- An edit cannot touch what the form does not show, such as the register or the collocations. `UpdateFlashcardInput` does not have those fields.
- The whole save is one transaction. If a part fails, nothing is saved.

### The example

- **A changed sentence is saved with the translation the form shows**, changed or not. So it never keeps a translation the user did not see next to it. If the AI wrote an example while the form was open, a sentence typed in an empty form is saved with a blank translation.
- A translation changed alone is saved alone.
- The change goes to the first example the card has at that moment. A card with none gets a new one. An example left with both fields blank is deleted. The other examples do not change.

### When the card becomes complete

- **A `PENDING` or `FAILED` card becomes `ENRICHED` when the user changed the translation or the meaning, and one of the two is not blank after the save.** It is stored in the same transaction as the fields. Study can then ask it, and the AI never writes on it.
- Any other edit keeps the status:
  - A `PENDING` card is still prepared by the AI, with the word as it is now. The AI's note replaces the other fields.
  - A word added from Suggest already has a translation. Correcting only its word leaves it to the AI.
  - A `FAILED` card stays `FAILED`.
- `CAPTURE_CURRENT.md` §While the AI prepares the card says what happens when the edit arrives while the AI is answering.

### Leaving

- Close goes back without saving, and does not ask.
- A delete asks first. Then it leaves this screen and the Card Detail of the card, and lands where the card was opened from. For that, `EditFlashcardRoute` must carry the same `deckId` as the `CardDetailRoute` below it.
- The app root offers the undo (`ARCHITECTURE.md` §Undo after a delete). Undo brings the card back as it was last saved. What was typed and not saved is lost.

## Failures

- **The word is blank**: an error under the field, and Save is disabled.
- **The card cannot be read**: a message, and the form stays open with empty fields. A save from it writes only what the user typed.
- **The save fails**, also because the card was deleted meanwhile: a message, and the text stays in the form.
- **The delete fails**: a message. The text stays, and no undo is offered.

## Limits

- Only the first example can be edited.
- Correcting the word of a `FAILED` card does not send it to the AI again, and Card Detail keeps the old cause. The user completes it by writing a translation or a meaning.
- Edit does not check whether the deck already has the word.
- A completed card cannot be sent to the AI again. A field the user cleared by mistake must be typed again.
