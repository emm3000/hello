# 38: Edit card: the AI overwrites what the user wrote by hand

Status: needs-info
Device: emulator
Blocked by: 26, 27
**Branch:** fix/38-enrichment-overwrites-a-hand-edit

Missing: the owner's answer to "when the user fills in a card that is still being prepared, does the AI leave it alone?". This ticket assumes yes.
Capture a word offline, open the card while it reads "Preparing…", tap Edit, write the translation and the meaning, Save. `UpdateFlashcardUseCase` completes only a `FAILED` card, so this one stays `PENDING`. When the connection returns, `EnrichCapturedFlashcardUseCase` calls `repository.update` with the generated note and replaces what the user wrote. Found by reading in the review of ticket 27, not run.
Row 4: loss of user data. No schema change expected; if one is needed, stop and report.
Rule: a `PENDING` or `FAILED` card whose saved edit has a translation or a meaning is complete, as a card written in Capture's manual mode is, and the AI never writes on it. An edit that leaves both blank keeps it pending, and the AI prepares the word as it reads now.

## Acceptance
- [ ] Reproduced first, by a test and on the emulator with airplane mode; the comments say what was seen.
- [ ] After the edit the card is `ENRICHED`, due in Study, and keeps the user's text once the connection returns.
- [ ] The edit wins also when it lands while the AI is answering: the check and the write of the generated note share one transaction.
- [ ] A word corrected on a pending card, with both fields blank, is enriched with the corrected word.
- [ ] A card the AI must leave alone ends its work as a success: no retry, no `EnrichmentFailed` event.
- [ ] A `FAILED` card completed by hand behaves as today when a meaning is given; the comments name the change when only a translation is.
- [ ] `EDIT_FLASHCARD_CURRENT.md`, `CAPTURE_CURRENT.md` §Enrichment pipeline and the tests describe the rule; `scripts/check` green
