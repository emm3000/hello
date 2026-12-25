# 45: Edit card: saving erases what the form does not show

Status: ready-for-agent
Device: emulator
Blocked by: 36, 38
**Branch:** fix/45-edit-writes-only-what-changed

`EditFlashcardViewModel.handleSubmit` sends seven fields. `UpdateFlashcardInput` fills the rest with blanks and the `update` query writes the whole row, so every save from Edit erases what the AI wrote elsewhere on the card: note type and summary, register, level, domain, lemma, why useful, usage pattern, irregular forms, collocations, common mistake, confusable words, cloze sentence, source context and warnings. It is so in v1.11.2.
Same cause, second case: Edit opened while the card reads "Preparing…" keeps its empty form. If the AI finishes and the user then saves, the AI's translation, meaning and example are erased too. Both found by reading in the review of ticket 38, not run.
Row 4: loss of user data. No schema change; a new query is expected. Read `docs/EDIT_FLASHCARD_CURRENT.md`, `LOCAL_FIRST.md` and the comments of ticket 38.
Rule: a save from Edit writes only the fields the user changed since the form opened. Everything else stays as it is stored at that moment. The AI's own write (`saveNoteIfStillPending`) still replaces the whole note.

## Acceptance
- [ ] Reproduced first, by a test on a real database and on the emulator: which fields an edit of only the translation erases today.
- [ ] After the fix that edit changes the translation and `updatedAt`, and nothing else on the card or its examples.
- [ ] A form opened on a pending card and saved after the AI finished keeps the AI's text in every field the user did not touch, and the user's text in the ones they did.
- [ ] Clearing a field on purpose still clears it, the example included.
- [ ] The rules of ticket 38 hold, with its tests unchanged: a translation or a meaning completes the card, and a corrected word on a pending card is prepared again.
- [ ] A type says which fields an edit can change, so a caller cannot blank the others by leaving them out.
- [ ] Cards already erased are not repaired; the comments say whether the lost fields can be recovered.
- [ ] `EDIT_FLASHCARD_CURRENT.md` describes the rule; `scripts/check` green
