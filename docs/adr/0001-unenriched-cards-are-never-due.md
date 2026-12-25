# A card without a back face is never due

Replaced in part by ADR 0012: Library marks every failed card and Card Detail offers the retry, not Capture.

Capture saves a word at once and the AI fills in the rest later, so a card can exist with nothing on its back. We keep such a card out of every study session until it is enriched, because grading an empty answer would feed FSRS a meaningless review. The view `StudiableFlashcard` in `Flashcard.sq` holds the rule in one place, and the due queries read from it.

## Consequences

A card whose enrichment failed would vanish without a trace, so Capture must always show the failed cards and offer a retry.
