# Saving a word never waits for the AI

The daily job of the app is a study session, so adding a word must be quick. Capture is one field: the word is saved at once, and the AI fills in the card later, in the background. The user does not approve the note first; they can change it later in Edit.

## Considered options

- **A card wizard: choose a mode, type, wait for the AI, review the note.** Built and removed. It asked for a mode before the user had typed anything, and Save came only after an AI wait of 8 to 12 seconds and an editor for advanced users.

## Consequences

A card can exist with nothing on its back. ADR 0001 says what happens to it.
