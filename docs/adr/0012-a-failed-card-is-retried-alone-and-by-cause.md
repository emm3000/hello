# A failed card is retried alone, and by its cause

Some failures cannot be fixed by trying again: a word the AI refuses, or a device that App Check rejects. So each failed card stores its cause, and Card Detail offers the one action that can help: try again, or write the card by hand. When the credits are used up, trying again waits for the daily reset.

This replaces the consequence in ADR 0001 that Capture must always show the failed cards and offer the retry. Capture shows only the ones saved in the current visit; Library marks every failed card.

## Considered options

- **One Retry button in Capture for every failed card.** Built and removed. It appeared even when the screen listed no failed card, and it sent all of them again, also the ones that could only fail again.
