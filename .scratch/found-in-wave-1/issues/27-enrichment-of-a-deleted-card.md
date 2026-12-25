# 27: Undo: enrichment that finishes on a deleted card

Status: done
Device: none
Blocked by: 23
**Branch:** fix/27-enrichment-of-a-deleted-card

Capture a word, delete the card while its enrichment runs, let the enrichment finish, undo the delete. The card's own update is guarded by `deletedAt IS NULL`, but `populate` in `DefaultFlashcardRepository.kt` inserts live examples without checking the card, so undo can bring back the old and the new examples together, and a card that is never undone keeps live examples. Found by reading in the review of ticket 23, not run.
Row 4: deletion and restore of user data. No schema change expected; if one is needed, stop and report. Read `ARCHITECTURE.md` §Undo after a delete and `LOCAL_FIRST.md`.

## Acceptance
- [x] A `:data` test reproduces it first; if it cannot happen, the comments show why with path:line, the ticket closes with that answer and no code changes.
- [x] A deleted card gains no live example, whatever finishes after the delete.
- [x] After undo the card has one set of examples and an enrichment status that matches them, and a card left pending is enriched again by the existing retry path; the comments name that path.
- [x] Tests cover enrichment finishing with success and with failure on a deleted card, and undo before and after it finishes.
- [x] `DefaultFlashcardRepository.kt` does not grow past its entry in `config/file-length-baseline.txt`.
- [x] `docs/` describes the final behavior where it covers enrichment; `scripts/check` green

## Comments

**Defect, reproduced on the unfixed code (`9dc417de`)** by `EnrichmentOfDeletedCardTest`, which runs the real `EnrichCapturedFlashcardUseCase` on an in-memory database and deletes the card between its writes.

**Cause.** `EnrichCapturedFlashcardUseCase.kt:24-29` stores a result in four separate transactions: `update`, `recordPromptVersion`, `upsertExamples`, `updateEnrichmentStatus`. A delete while the AI answers was already safe, because `update` refuses a deleted card. The defect needs the delete to land after `update` and before `upsertExamples`, a very short window. Then the examples went in alive, the status write did nothing, and the worker reported success.

**Correction to the ticket.** Old and new examples together were reproduced by calling `upsertExamples` on a deleted card, not through the whole enrichment: `update` removes the old examples first, so there the visible damage was the live example on the deleted card.

**Fix.** `upsertExamples` refuses a deleted card inside its transaction. The check is the one `update` and `softDeleteFlashcard` already had, now in one function. No schema or `Flashcard.sq` change, and no new text or screen.

**Retry path of a card left pending**
- A refused write throws `IllegalStateException`. `EnrichmentRetryPolicy.kt:18` makes it retryable and `FlashcardEnrichmentWorker.retryOrGiveUp` returns `Result.retry()`, so the same work runs again after its backoff of at least 5 minutes. An attempt on a card that is still deleted stops at `fetchById`, before any AI call.
- When the work had already ended, `AppStartupCoordinator.requeuePendingEnrichments` queues the card on the next launch.

**Remaining limit.** If the delete lands after the examples and before the `ENRICHED` status, the undone card has its content and its one set of examples but reads "Preparing…" until the next launch, when it is enriched again. An enrichment that fails for good while the card is deleted also waits for the next launch. Both were so before this change. Storing the whole result in one transaction would remove the first case; it changes `FlashcardRepository` in `:domain` and its fakes, outside this ticket's area.

**Red runs, on the unfixed code**
- `a card deleted just before its examples are stored gains none, and is enriched again after undo`: `expected:<[]> but was:<[Can I borrow your pen?]>`
- `examples stored for a deleted card do not come back with its own after undo`: `expected:<[May I borrow this?]> but was:<[May I borrow this?, Can I borrow your pen?]>`

**Red runs by mutation.** The other tests passed before the fix, so production code was broken on purpose and put back.
- `a card deleted while the AI answers keeps its earlier example, and is enriched again after undo`, with no check in `update` nor `upsertExamples`: `expected:<[]> but was:<[Can I borrow your pen?]>`
- `a card deleted just before it is marked enriched comes back pending, and is enriched again`, with the status written on a deleted card: `expected:<PENDING> but was:<ENRICHED>`
- `an enrichment that fails on a deleted card leaves it pending, to be enriched after undo`, same mutation: `expected:<PENDING> but was:<FAILED>`
- `a delete undone while the AI answers ends enriched with one set of examples`, with earlier examples never replaced: `expected:<[Can I borrow your pen?]> but was:<[May I borrow this?, Can I borrow your pen?]>`
- `a delete undone before the examples are stored ends enriched with one set of examples`, with the undo not restoring the card: `Flashcard already deleted: card-1`
- `a delete undone before the enrichment fails ends failed with the earlier example`, with the undo not restoring examples: `expected:<[May I borrow this?]> but was:<[]>`
- `examples that cannot be stored leave the earlier ones in place`, without the transaction: `expected:<[May I borrow this?]> but was:<[]>`

**Not run.** The worker and WorkManager's retry: `:data` tests cannot reach them, and the ticket has no device. The retry path above was read in the code; the tests run the next attempt by calling the use case again.

**Not covered.** Live examples that an earlier build left on a deleted card stay in the database. They show only if that card is undone.

**Checks.** `scripts/check` green in the hook of every commit. `DefaultFlashcardRepository.kt` went from 319 to 318 lines.

**Reading order**
1. `docs/CAPTURE_CURRENT.md` §Enrichment pipeline, last paragraph: the behavior in words. `ARCHITECTURE.md` §Undo after a delete points to it.
2. `data/src/main/kotlin/com/emm/data/flashcard/RequireFlashcardNotDeleted.kt`: the check.
3. `data/src/main/kotlin/com/emm/data/flashcard/DefaultFlashcardRepository.kt`: the three writes that use it; `upsertExamples` is the fix.
4. `data/src/test/kotlin/com/emm/data/flashcard/EnrichmentOfDeletedCardTest.kt`: every order of delete, undo and enrichment end.
5. `config/file-length-baseline.txt`: the lower limit.
