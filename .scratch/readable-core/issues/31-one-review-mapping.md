# 31: Data: map the review columns of a card once

Status: ready-for-agent
Device: none
Blocked by: 08
**Branch:** refactor/31-one-review-mapping

`FlashcardRowMapping.kt` has 347 lines: `mapFsrsCard` repeats one rule for three row types, and one `toDomainSummary` overload has no caller. Row 2. Ticket 08 already removed the `FlashcardsWithReview` row, its overloads and its query.
Decisions:
- The rule "a missing review column means a new card" exists once, over a small data class with the nullable review columns. Each row type only says which columns it has. A shared function with ten parameters fails `LongParameterList`.
- Code without callers is deleted: the `toDomainSummary` overload for `FlashcardsToReviewByDeck`, and the files `CreateFlashcardReviewRequest.kt`, `CreateFlashcardRequest.kt` and `CreateExampleRequest.kt`. Confirm each with `rg`.
- Row, domain and study shapes stay separate types (`principles.md` §7). `DefaultFlashcardRepository.kt` does not change: ticket 27 owns it.

Trap: the comment above `mapFsrsCard` explains why `nextReviewAt` is not set to now. It moves with the rule.

## Acceptance
- [ ] First commit, green before the mapping changes: `:data` tests read a reviewed card and a never-reviewed card through each remaining query (`flashcardsToReviewByDeck`, `flashcardsToReviewAllDecks`, `flashcardWithExamples`) and assert every `FsrsCard` field, `productionSince` included. A never-reviewed card is `NEW` and due.
- [ ] `rg 'FlashcardRowMapping|CreateFlashcardReviewRequest' data/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: four detekt entries and one length entry leave, none is added.
- [ ] `FlashcardWithReviewMappingTest` is named after what it reads now, the study session, and its KDoc about the deck detail crash leaves.
- [ ] Existing tests keep their assertions.
- [ ] `scripts/check` green
