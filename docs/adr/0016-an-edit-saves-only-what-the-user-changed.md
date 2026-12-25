# An edit saves only what the user changed

A card holds more than the Edit form shows, and the AI can write on a card while its form is open. A save must not erase either. So a save sends only the fields that differ from the ones the form opened with, and the rest stay as they are stored at that moment.

A changed example sentence is the exception: its translation is saved with it, as the form shows it, even if the user did not touch it.

## Considered options

- **Save the whole form.** Used and removed. Each save erased the 15 fields the form does not show. A form opened on a card still being prepared also erased what the AI had written meanwhile.
- **Save a changed sentence alone, like any other field.** Tried and dropped in review: the new sentence was stored with the AI's translation of another sentence.

## Consequences

A sentence typed while the AI finishes replaces the AI's sentence and has no translation until the user writes one.
