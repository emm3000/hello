# Current Capture

Last verified: 2026-12-24

## What it is for

The user types or dictates an English word and saves it. The card is stored at once, and the AI fills in the rest later, in the background (enrichment). The user can also write the card by hand, without the AI.

## Start here

- `CaptureViewModel.kt`: what Save does in each mode, and how the recent list follows the cards.
- `EnrichCapturedFlashcardUseCase.kt`: when the AI is asked, asked again, or left out.
- `FlashcardEnrichmentWorker.kt`: how the background work ends.

## Rules

A card is `PENDING` while it waits for the AI, `FAILED` when the AI gave up, and `ENRICHED` when it is complete. Only an `ENRICHED` card is studied (ADR 0001).

### Saving

- **With the AI**, the card is saved `PENDING`, with only the word. Saving never waits for the AI or the network (ADR 0010).
- **By hand**, the card is saved `ENRICHED`. It can be studied at once, and it is never sent to the AI. The Spanish translation is required because Study asks with it.
- Save refuses a word that is already in the deck, in both modes. Edit and the AI's note do not check, so either can still leave the same word twice in a deck.
- Being offline changes only the status text of a `PENDING` row. It never blocks Save.
- A second Save is ignored while the first one runs. The text fields stay enabled, so the keyboard stays open.
- After a save, the focus goes back to the word field with the keyboard open, ready for the next word. The new row is the confirmation, so there is no success message.
- Going back to the AI mode erases the translation and the meaning, and keeps the word. Manual mode stays on after a save.
- Dictation replaces the word. It does not add to it.

### Which deck

- `ObserveCaptureDecksUseCase` decides, for Capture and for Suggest. Store decks do not count while the user has a deck of their own.
- The word goes to the deck the user chose last. If there is none, or it does not count, the word goes to the oldest deck that does.
- The chosen deck is read again each time the decks change, not once. This is how a deck chosen in Capture is the one Suggest uses next.
- The "Saving to" picker appears only when more than one deck counts.

### Recent list

- It holds only the words saved in this visit. It survives going to Card Detail and back. A tap on any row opens its Card Detail.
- It follows the stored cards, so the status, the failure and the deck of a row change while the screen is open.
- The row of a deleted card is hidden, not removed. Undo brings it back in its place, unless its deck was deleted too. After the newest row is hidden, an older one is not treated as a new capture.
- TalkBack reads the newest row when it is saved and again when its status changes.

### Focus and keyboard

- When a field makes a save fail, the focus moves to that field and the screen scrolls it into view with its error. This follows the number of rejected saves, not the error on screen. So the same error twice moves the focus twice, and coming back to the screen with an old error moves nothing.
- Coming back to the screen with an old capture in the list moves nothing either. Only a new capture moves the focus.
- With the keyboard open, Save stays right above it, except in a short window. The part between the header and Save scrolls, and the focused field is scrolled into view.
- In a short window, under 480 dp high, such as a phone in landscape, nothing is fixed: the header and Save scroll too. Otherwise the keyboard leaves no room for the field. The rule reads the height of the window, not its orientation.
- The undo offer must not cover Save or the screen's messages, so both are marked with `undoOfferStaysAbove` (`ARCHITECTURE.md` §Undo after a delete).

### While the AI prepares the card

- Each card has one unit of background work, which waits for a connection. Each time the app starts, it asks again for every `PENDING` card, and that never cancels work already waiting or running (ADR 0011).
- **The AI writes only on a card that is still `PENDING` and still has the word that was sent.** The check and the whole note share one transaction. Marking a card `FAILED` also checks, in one transaction, that it is still `PENDING`.
- **A translation or a meaning the user writes wins.** Any other field written on a `PENDING` card is replaced by the AI's note. Writing one of those two in Edit completes a `PENDING` or `FAILED` card (`EDIT_FLASHCARD_CURRENT.md`), and the AI never writes on it after that:
  - Before the work runs: the AI is not called.
  - While the AI is answering: its answer, or its error, is dropped.
  - After an error, before `FAILED` is stored: `FAILED` is not stored.
  - In all three the work ends as a success, with no retry and no `enrichment_failed` event.
- An edit that corrects only the word keeps the card `PENDING`. An answer or an error for the old word is dropped, except in one case (see Limits), and the same work asks again with the new word. This can cost another credit.
- A form opened before the AI finished, and saved after, writes only the fields the user changed. A changed example sentence is saved with the translation the form shows.
- **A deleted card gains nothing from the AI**, and it is never marked `FAILED`. If it was `PENDING` when it was deleted, Undo brings it back `PENDING`, with the examples it had, and it is enriched again. An attempt made while it was deleted is tried again after a wait of 5 minutes or more. If there were no attempts left, the next launch asks again.

## Failures

### When a save fails

- **The word is already in the deck**, or **the translation is missing**: the error shows under the field, and goes away when the user changes it. In manual mode Save is disabled without a translation, so only the keyboard's Send key reaches that error.
- **Anything else**: a message above Save, or at the bottom of the screen in a short window. What the user typed stays.
- **Dictation fails, or the microphone is denied**: a message in the same place.

### When the AI fails

| What happened | What the app does | What the row says |
|---|---|---|
| No connection when the work should start | Waits, and the card stays `PENDING` | "Waiting for connection" |
| Timeout, server error, expired session, or an unknown error | Tries 3 times, with longer waits from 5 minutes, then `FAILED` | "Couldn't reach the AI." |
| The note breaks a rule of ours | Asks once more, saying which rules broke. If the new note breaks one too, `FAILED` | "Couldn't reach the AI." |
| The AI refuses the word | `FAILED` at once | What is wrong with the word |
| App Check rejects the device | `FAILED` at once | "AI isn't available on this device." |
| No credits left today | `FAILED` at once | "Daily AI limit reached." |

- The card stays `PENDING` between attempts. `FAILED` means the app has given up.
- A new kind of error is retried and shown as technical until `EnrichmentRetryPolicy` and `EnrichmentFailures` name it.
- The card stores a code for the cause. A refusal without a code counts as a word we could not understand, and a `FAILED` card without a code counts as technical. The server's own text is stored but never shown.
- Nothing retries a `FAILED` card by itself, and Capture has no retry button. Card Detail offers what can help (ADR 0012).

## Limits

- Capture shows no preview of the note, does not edit it, and does not warn that the credits are running out.
- A card written by hand has no phonetics and no examples.
- Without any deck, Save is disabled and nothing says why. The app does not let the user delete the last deck, so this needs a database with no decks.
- After Undo, a card that is waiting for the next launch still says "Preparing…".
- If the user corrects the word in the milliseconds between an error and its `FAILED` status, the corrected card ends `FAILED` with the cause of the old word. Nothing the user wrote is lost.
