# 45: Edit card: saving erases what the form does not show

Status: done
Device: emulator
Blocked by: 36, 38
**Branch:** fix/45-edit-writes-only-what-changed

`EditFlashcardViewModel.handleSubmit` sends seven fields. `UpdateFlashcardInput` fills the rest with blanks and the `update` query writes the whole row, so every save from Edit erases what the AI wrote elsewhere on the card: note type and summary, register, level, domain, lemma, why useful, usage pattern, irregular forms, collocations, common mistake, confusable words, cloze sentence, source context and warnings. It is so in v1.11.2.
Same cause, second case: Edit opened while the card reads "Preparing…" keeps its empty form. If the AI finishes and the user then saves, the AI's translation, meaning and example are erased too. Both found by reading in the review of ticket 38, not run.
Row 4: loss of user data. No schema change; a new query is expected. Read `docs/EDIT_FLASHCARD_CURRENT.md`, `LOCAL_FIRST.md` and the comments of ticket 38.
Rule: a save from Edit writes only the fields the user changed since the form opened. Everything else stays as it is stored at that moment. The AI's own write (`saveNoteIfStillPending`) still replaces the whole note.

## Acceptance
- [x] Reproduced first, by a test on a real database and on the emulator: which fields an edit of only the translation erases today.
- [x] After the fix that edit changes the translation and `updatedAt`, and nothing else on the card or its examples.
- [x] A form opened on a pending card and saved after the AI finished keeps the AI's text in every field the user did not touch, and the user's text in the ones they did. A changed sentence is the exception: it is saved with its translation as the form shows it, so it never keeps the AI's translation of another sentence. A translation changed alone is saved alone.
- [x] Clearing a field on purpose still clears it, the example included.
- [x] The user's own text completes a card: a `PENDING` or `FAILED` card is completed by a save where the user changed the translation or the meaning and one of them is not blank. A word added from Suggest is pending with a translation already in it, so correcting only its word keeps it pending and the AI prepares it again; after ticket 38 that save completes it without a meaning.
- [x] Every other rule of ticket 38 holds with its tests unchanged; the comments name each test that had to change and why.
- [x] A type says which fields an edit can change, so a caller cannot blank the others by leaving them out.
- [x] Cards already erased are not repaired; the comments say whether the lost fields can be recovered.
- [x] `EDIT_FLASHCARD_CURRENT.md` describes the rule; `scripts/check` green

## Comments

**Reproduced on the unfixed code (`7ff41132`).**
- Test, with the real ViewModel and repositories on an in-memory SQLite database: `an edit of only the translation changes nothing else on the card or its examples`. The save erased 15 fields: note type, note summary, register, level, domain, lemma, why useful, usage pattern, irregular forms, collocations, common mistake, confusable words, cloze sentence, source context and warnings. It also gave every example a new `updatedAt`.
- `hello-2`, case 1: captured `stumble`, the AI prepared it, changed only the translation. The same fields were blank in the app's database.
- `hello-2`, case 2: captured `rehearse` in airplane mode, opened Edit while it was pending, reconnected and let the AI finish, typed a translation, saved. The card kept only the word and that translation, and the AI's example was deleted.

**Cause.** The form sent its seven fields as they stood, `UpdateFlashcardInput` filled the rest with blanks, and one query wrote the whole row.

**Fix.** One rule, in `EditFlashcardViewModel.changesSinceOpened`: a field that reads as it did when the form opened is sent as `null`. A changed sentence takes its translation with it as the form shows it (`exampleTranslationToSave`). `UpdateFlashcardInput` holds only what the form can edit, and `null`, its default, means "leave it as it is stored". The new query `updateChangedFields` keeps the stored value for each `null`. The AI's whole note has its own type, `GeneratedFlashcardContent`. No schema change: two new queries, and `update` is now `replaceContent`, used only by the AI.

**The interleavings.** F is the form opened on a pending card, W is the worker, each write is one transaction:
1. F opens, W stores its note, F saves: only what the user changed is written over the note.
2. F opens, W stores its note, F saves untouched: the note stays whole.
3. F opens, F saves a translation or a meaning, W answers: the card is complete and the answer is dropped.
4. F opens, F saves only a corrected word, W answers for the old word: the answer is dropped and W asks again, also when the card has a translation from Suggest.
5. F opens, W marks the card `FAILED`, F saves a translation: the card is complete and carries no failure.
6. F opens showing an example, W replaces the examples, F saves a changed sentence: it goes on the card's example of that moment, with the translation the form shows. A sentence cleared in F deletes that example when the form shows no translation.
7. F opens, the card is deleted, F saves: nothing is written and the form reports the error.

**Seen on `hello-2` with the fix**
- `whistle`, only the translation changed: the translation and `updatedAt` are the only differences in the card and its example. Then both example fields cleared: the example is gone and nothing else changed.
- `shrug`, form open while the AI finished, translation and sentence typed: both kept, the example with a blank translation, and the AI's word ("to shrug"), meaning, phonetics and every hidden field in place.
- `spicy`, added from Suggest and corrected offline to `spicy food`: stayed `PENDING` with its translation, and the AI prepared it after reconnecting. The AI named it `spicy` again.

**Red runs.** The first version of `EditFlashcardSaveTest` was run whole against the code of `7ff41132`; 8 of its 17 tests failed:
- `an edit of only the translation changes nothing else on the card or its examples`: `expected: …type=Word, note=Sirve para hablar de prestamos., register=Neutral…` `but was: …type=, note=, register=…`
- `clearing fields blanks them and leaves the others`, and `a form whose card could not be read writes only what was typed`: the same hidden fields blank
- `a translation typed while the AI finishes keeps the rest of what the AI wrote`: `expected: …meaning=to take something and return it later…` `but was: …meaning=, translation=tomar prestado, phonetic=…`
- `a form saved untouched after the AI finishes keeps everything the AI wrote`, and `a word corrected after the AI finished keeps the rest of what the AI wrote`: the same comparison failure
- `a sentence typed while the AI finishes takes the place of the AI's sentence`, reworded after the review: `List has more than one element.`
- `a suggested word corrected with its translation untouched is prepared again by the AI`: `expected: PENDING but was : ENRICHED`

The other nine passed on the old code: they hold what must not change, such as clearing a field, removing an example and saving nothing when one write fails. Only two were written before the fix: `an edit of only the translation changes nothing else on the card or its examples` and `a translation typed while the AI finishes keeps the rest of what the AI wrote`. The other 15 were written after it, and run against the old code to see which go red.

**After the first review.** The first version stored a new sentence with the AI's translation of another one. Red against that version (`0525ecd8`), before the rule changed:
- `a sentence typed while the AI finishes is stored with a blank translation`: `expected: … bike., translation=, type=main…` `but was : … bike., translation=Puedo pedirte prestado tu lapicero?, type=main…`
- `a sentence cleared after the AI replaced the example leaves no orphan translation`: `expected to be empty` `but was: [FlashcardExample(… text=, translation=Puedo pedirte prestado tu lapicero?…`
- `a sentence changed after the AI replaced the example keeps the translation the form shows`: `expected: Me prestaron algo.` `but was : Puedo pedirte prestado tu lapicero?`

Added at the same time and green from the start: `an example translation typed while the AI finishes keeps the AI's sentence`, `an edit of the first sentence keeps its translation and leaves the second example untouched`, `a failed card whose word is corrected stays failed`, and `Submit does not send a field that was changed and changed back` in `EditFlashcardViewModelTest`.

**Tests of ticket 38 that changed.** No rule and no assertion changed.
- `a card completed by hand while the AI answers keeps what the user wrote` (`HandEditDuringEnrichmentTest`): the edit has no list of examples now, so the hand-written sentence goes in `exampleText`.
- `EnrichCapturedFlashcardUseCaseTest`, `FindPendingEnrichmentsUseCaseTest`, `RetryEnrichmentUseCaseTest`, `AppStartupCoordinatorTest` and `DefaultFlashcardRepositoryPromptVersionTest`: only the name of the type of the AI's note. The last one also writes out every field, since that type has no defaults now.

Two older tests of `EditFlashcardViewModelTest` changed because the form no longer sends untouched fields: `Submit saves an unenriched card whose only content is the word`, and `Submit sends only the fields the user changed`, formerly `Submit keeps the examples tail the form never showed and the untouched meaning`.

**Cards already erased.** Not repaired. The 15 fields are overwritten in place, with no copy in the database. The only way back is a backup exported before the edit, and importing it replaces everything on the device. An example deleted by case 2 is still in `FlashcardExample` with a `deletedAt`, but nothing in the app shows it. A completed card cannot be sent to the AI again.

**Limits of the rule**
- An ordinary edit of only the sentence keeps the translation the form shows next to it, as before. The user sees it there and can change it.
- A sentence typed while the AI finishes replaces the AI's sentence and drops its translation, so that example stays without one until the user writes it.
- An example, phonetics or part of speech typed on a card that is still pending does not complete it, so the AI replaces it, as in ticket 38.

**Cards left on `hello-2`:** `stumble` and `rehearse` (erased by the old build), `whistle`, `to shrug` twice (the older one from before the review, with the mismatched translation), `spicy`. The other six were there before. Airplane mode is off.

**Evidence**, five frames and the screen tree of each:
- `/Users/emm/AndroidStudioProjects/Hello-editing/.evidence/45-before-detail-after-late-save-7ff41132.f1.png`: case 2 on the old build.
- `/Users/emm/AndroidStudioProjects/Hello-editing/.evidence/45-form-open-while-ai-finishes-574ec9d4.f1.png`: case 2 with the fix.
- `/Users/emm/AndroidStudioProjects/Hello-editing/.evidence/45-translation-only-7c92d1bc.f1.png`: case 1 with the fix; the hidden fields were compared in the database.
- `/Users/emm/AndroidStudioProjects/Hello-editing/.evidence/45-suggested-word-corrected-offline-7c92d1bc.f1.png`

`7c92d1bc` is the fix before the rebase on ticket 43 and the review. Since then `app/src/main` differs in ticket 43's `StoreModule.kt` and in the translation of a changed sentence, which its two captures do not exercise. `574ec9d4` has the final code.

**Checks.** `scripts/check` green in the hook of every commit, and per commit in `scripts/ready`.

**Reading order**
1. `docs/EDIT_FLASHCARD_CURRENT.md` §Submit: the rule in words.
2. `domain/src/main/kotlin/com/emm/domain/flashcard/UpdateFlashcardInput.kt`: what an edit can change.
3. `app/src/main/kotlin/com/emm/hello/newfeatures/card/EditFlashcardViewModel.kt`: `changesSinceOpened`, the rule itself.
4. `data/src/main/kotlin/com/emm/data/flashcard/DefaultFlashcardRepository.kt`: `update`, the edit's transaction, the first example and when a card is complete.
5. `data/src/main/sqldelight/com/emm/data/Flashcard.sq` and `FlashcardExample.sq`: `updateChangedFields` and `updateText`.
6. `domain/src/main/kotlin/com/emm/domain/flashcard/GeneratedFlashcardContent.kt`: the AI's whole note, the old `UpdateFlashcardInput` under its own name.
7. `app/src/test/java/com/emm/hello/newfeatures/card/EditFlashcardSaveTest.kt`: the interleavings above. It needs `sqlite-driver` in the tests of `:app`, added in `app/build.gradle.kts`.
8. The rest follows the new name of the AI's note.
