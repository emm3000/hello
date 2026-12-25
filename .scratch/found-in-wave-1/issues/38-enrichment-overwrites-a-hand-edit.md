# 38: Edit card: the AI overwrites what the user wrote by hand

Status: done
Device: emulator
Blocked by: 26, 27
**Branch:** fix/38-enrichment-overwrites-a-hand-edit

Decided by the owner on 2026-12-24: when the user fills in a card that is still being prepared, the AI leaves it alone.
Capture a word offline, open the card while it reads "Preparing…", tap Edit, write the translation and the meaning, Save. `UpdateFlashcardUseCase` completes only a `FAILED` card, so this one stays `PENDING`. When the connection returns, `EnrichCapturedFlashcardUseCase` calls `repository.update` with the generated note and replaces what the user wrote. Found by reading in the review of ticket 27, not run.
Row 4: loss of user data. No schema change expected; if one is needed, stop and report.
Rule: a `PENDING` or `FAILED` card whose saved edit has a translation or a meaning is complete, as a card written in Capture's manual mode is, and the AI never writes on it. An edit that leaves both blank keeps it pending, and the AI prepares the word as it reads now.

## Acceptance
- [x] Reproduced first, by a test and on the emulator with airplane mode; the comments say what was seen.
- [x] After the edit the card is `ENRICHED`, due in Study, and keeps the user's text once the connection returns.
- [x] The edit wins also when it lands while the AI is answering: the check and the write of the generated note share one transaction.
- [x] A word corrected on a pending card, with both fields blank, is enriched with the corrected word.
- [x] A card the AI must leave alone ends its work as a success: no retry, no `EnrichmentFailed` event.
- [x] A `FAILED` card completed by hand behaves as today when a meaning is given; the comments name the change when only a translation is.
- [x] `EDIT_FLASHCARD_CURRENT.md`, `CAPTURE_CURRENT.md` §Enrichment pipeline and the tests describe the rule; `scripts/check` green

## Comments

**Reproduced on the unfixed code (`d60bd6ba`).**
- Test: `a pending card completed by hand keeps the user's text when the AI runs later`, with the real use cases on an in-memory SQLite database: `expected:<[toma]r prestado> but was:<[pedi]r prestado>`. In the final file it is `a pending card completed by hand is never sent to the AI`.
- `hello-1`, airplane mode: captured `gather`, wrote "my own meaning" and "mi traduccion", saved. The card still read "Preparing…" and was `PENDING`. With the connection back it became `get together` / "to meet or come together in a group" / "reunirse". The AI replaced the word too.

**Cause.** `UpdateFlashcardUseCase` completed only a `FAILED` card, and `EnrichCapturedFlashcardUseCase` wrote its answer without looking at the card again, in four separate transactions.

**Fix.** The edit completes the card in the transaction that saves its fields. The enrichment stores its whole note in one transaction that first checks the card is still `PENDING` with the word that was sent. No schema and no `.sq` change.

**The interleavings**, W is the worker and U is the user saving the edit:
1. U completes the card, W starts: W reads `ENRICHED` and stops without calling the AI.
2. W reads `PENDING` and calls the AI, U completes the card, the answer arrives: the transaction finds `ENRICHED`, writes nothing, and the work ends as a success.
3. As 2, but the AI fails: W reads the card again, drops the error and ends as a success.
4. As 3, but U saves after that second read: `markFailedIfStillPending` writes nothing and returns `false`, so the worker ends as a success with no `EnrichmentFailed` event.
5. W calls the AI for `borow`, U corrects it to `borrow` with both fields blank, an answer or an error for `borow` arrives: it is dropped and W asks again for `borrow`. This costs a second credit.

**Seen on `hello-1` with the fix**
- `scatter`, edited offline: `ENRICHED` at once and no "Preparing…". After reconnecting the work ended `SUCCESS` in 0.1 s and the text stayed.
- `umbrela`, corrected offline to `umbrella` with both fields blank: enriched as `umbrella` / "paraguas".
- `stumble`, saved while the AI was answering: work started 20:56:21.0, saved 20:56:22.5, work ended `SUCCESS` 20:56:27.0. The user's text stayed, with prompt version 0 and no AI example.
- All of them are in the due query (`StudiableFlashcard`, no review yet).

**A `FAILED` card.** With a meaning it behaves as before. The change: with only a translation it now becomes `ENRICHED`, and before it stayed `FAILED`. With both blank it stays `FAILED`, as before.

**Red runs, before the fix**
- `a pending card saved with only a translation is complete and due in Study`, and the same with only a meaning: `expected:<ENRICHED> but was:<PENDING>`
- `a failed card saved with only a translation is complete and carries no failure`, and the same with only a meaning: `expected:<ENRICHED> but was:<FAILED>`. The meaning case is red because the rule moved from the use case to `FlashcardRepository.update`, not because it was broken.
- `an edit whose card cannot be marked complete saves nothing`: `java.lang.AssertionError` on `edit.isFailure`
- `a card completed by hand while the AI answers keeps what the user wrote`: `expected:<[toma]r prestado> but was:<[pedi]r prestado>`
- `a word corrected while the AI answers is prepared again with the corrected word`: `expected:<bor[r]ow> but was:<bor[]ow>`
- `a card completed by hand while the AI fails ends its work without an error`: `IllegalStateException: no connection`
- `a word corrected while the AI rejects the old one is prepared with the corrected word`: `AmbiguousGenerationInputException: unknown word`
- `a card completed by hand before its failure is stored is not marked failed`: `expected:<ENRICHED> but was:<FAILED>`
- `a generated note that cannot be stored whole leaves the card as it was`: `expected:<[]> but was:<[pedir prestado]>`

Passed from the start, so no red run: `a pending card whose word is corrected is prepared with the corrected word`, `an edit that leaves translation and meaning blank keeps the status of the card`. Written after the fix, never seen red: `a card deleted while the AI fails reports an error to retry, and is enriched again after undo`.

**Tests removed.** Three tests of `EnrichmentOfDeletedCardTest` put a delete between the four writes of an enrichment. There is one write now, so those orders cannot happen; this also closes the first remaining limit of ticket 27. `MarkEnrichmentFailedUseCase` only forwarded a call, so it left with its test. The status tests of `UpdateFlashcardUseCaseTest` moved to `DefaultFlashcardRepositoryUpdateTest`, where the rule runs.

**Not run.** The worker has no unit test: "no retry, no event" is tested up to the value the worker branches on, and the `SUCCESS` result was seen on the device for cases 1 and 2 only.

**Remaining limits**
- Upgrade: a card completed by hand on the old version and still `PENDING` when the app is updated is overwritten once by the AI. The old version stored nothing that tells it apart from a card waiting for the AI: a word added from Suggest is also `PENDING` with a translation.
- A correction with both fields blank that lands in the instant between the second read and the `FAILED` status, a few milliseconds, leaves the corrected card `FAILED` with the old word's cause. Nothing the user wrote is lost.
- An example, phonetics or part of speech written on a pending card with translation and meaning blank is replaced by the AI, as the rule says.
- A word added from Suggest is pending with a translation already filled in, so any save from Edit completes it, even one that only corrects the word.

**Found, not fixed: goes in ticket 45.** The user opens Edit while the card is pending, the AI finishes, and the user saves the old form with translation and meaning blank. The card is `ENRICHED` by then, so the save blanks what the AI wrote and the card stays in Study with an empty back. It was so before this change. Found by reading; `an edit that leaves translation and meaning blank keeps the status of the card` shows the status half.

**Cards left on `hello-1`:** `get together` (captured as `gather`), `scatter`, `umbrella` (captured as `umbrela`), `whisper`, `stumble`. Airplane mode is off.

**Evidence**, in `/Users/emm/AndroidStudioProjects/Hello-handedit/.evidence/`
- `38-before-offline-edit-d60bd6ba.png`, `38-before-reconnected-d60bd6ba.png`: the defect.
- `38-edited-while-answering-376d7916.png`, `38-library-after-376d7916.png`: the fix.

**Checks.** `scripts/check` green in the hook of every commit; `:app:assembleDebug` and the install on `hello-1` succeeded.

**Reading order**
1. `docs/CAPTURE_CURRENT.md` §Enrichment pipeline and `docs/EDIT_FLASHCARD_CURRENT.md` §Submit: the rule in words.
2. `domain/src/main/kotlin/com/emm/domain/flashcard/CreateFlashcardInput.kt`: `completesCard`, the rule itself.
3. `data/src/main/kotlin/com/emm/data/flashcard/DefaultFlashcardRepository.kt`: `update`, the edit's transaction.
4. `domain/src/main/kotlin/com/emm/domain/authoring/EnrichCapturedFlashcardUseCase.kt`: when the AI is asked, asked again or left out.
5. `data/src/main/kotlin/com/emm/data/flashcard/DefaultFlashcardEnrichmentRepository.kt`: the check and the write in one transaction.
6. `data/src/main/kotlin/com/emm/data/flashcard/FlashcardContentWrites.kt`: the writes both transactions share, moved here unchanged.
7. `app/src/main/kotlin/com/emm/hello/enrichment/FlashcardEnrichmentWorker.kt`: how the work ends.
8. `data/src/test/kotlin/com/emm/data/flashcard/HandEditDuringEnrichmentTest.kt`: the interleavings above.
9. `data/src/test/kotlin/com/emm/data/flashcard/DefaultFlashcardRepositoryUpdateTest.kt`: which edits complete a card.
10. The other test files only follow the changed interfaces.
