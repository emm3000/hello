# Current Card Detail

Last verified: 2026-12-24

## What it is for

Card Detail shows one saved card. From here the user can hear it, edit it or delete it, and can fix a card that the AI could not prepare. It opens from Library, and from the recent list in Capture.

## Start here

- `FlashcardDetailViewModel.kt`: loading, retrying and deleting.
- `EnrichmentFailureCause.kt`: which failures can be tried again.
- `CardDetailRoute.kt`: what starts the loading, and the speech.

## Rules

### Loading

- The card is loaded each time the screen comes back, not once in the ViewModel. `CardDetailDestination` sends `Load` from a `LaunchedEffect`. `ON_RESUME` does not work for this: the activity stays resumed while the user moves inside the app.
- The screen follows the stored card, so a new status shows while it is open.

### A card the AI has not prepared

A `PENDING` card says "Preparing…". A `FAILED` card says why, and offers one action at most (ADR 0012):

| Cause | Action |
|---|---|
| Technical | "Try again" |
| App Check rejected the device | "Write it myself" |
| A problem with the word | "Write it myself" |
| No credits left, before the reset | None; it says the time of the reset |
| No credits left, after the reset or with no reset time stored | "Try again" |

- "Try again" checks the cause and the credits again before it does anything. Then it moves only this card to `PENDING` and asks for its background work, the same work Capture uses (`CAPTURE_CURRENT.md` §While the AI prepares the card).
- Without a connection, the card says "Preparing…" and its work waits.
- "Write it myself" opens Edit. `EDIT_FLASHCARD_CURRENT.md` says when an edit completes the card.

### What it shows

- Only the first example of the card is shown.
- "You typed: …" appears when the card was saved for the AI, from Capture or Suggest, and its word has changed since. A change of capital letters does not count. Neither the AI nor an edit changes that stored text. A card written by hand never shows it. A card restored from a file made by v1.11.2 or earlier loses it, because those files do not hold that text.

### Speech

- Speech is not part of the MVI state, on purpose. The route owns it, as in Study, so it stops when the user leaves the screen.
- Only the English text has a speaker button, because the voice is fixed to US English.

### Delete

- A delete asks first. Then the app goes back to the screen before, and the app root offers the undo (`ARCHITECTURE.md` §Undo after a delete).

## Failures

- **The card cannot be read**: a message, and the app goes back.
- **The delete fails**: a message, and the card stays.
- **"Try again" cannot be saved**: a message, and the card stays `FAILED`.

## Limits

- "Try again" does not appear at the moment the credits reset. It appears the next time the card loads, for example when the user opens the screen again.
- If the phone cannot speak US English, the speaker buttons stay disabled and nothing says why.
