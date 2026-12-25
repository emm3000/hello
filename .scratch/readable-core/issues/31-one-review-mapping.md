# 31: Data: map the review columns of a card once

Status: ready-for-agent
Device: none
Blocked by: 08
**Branch:** refactor/31-one-review-mapping

`FlashcardRowMapping.kt` has 439 lines: `mapFsrsCard` repeats one rule for four row types, and two `toDomainSummary` overloads have no caller. Row 2. Blocked by 08, which removes the last use of the `FlashcardsWithReview` row.
Decisions:
- The rule "a missing review column means a new card" exists once, over a small data class with the nullable review columns. Each row type only says which columns it has. A shared function with ten parameters fails `LongParameterList`.
- Code without callers is deleted: the `toDomainSummary` overloads for `FlashcardsToReviewByDeck` and `FlashcardsWithReview`, every other `FlashcardsWithReview` overload, the query `flashcardsWithReview` in `Flashcard.sq`, and the files `CreateFlashcardReviewRequest.kt`, `CreateFlashcardRequest.kt` and `CreateExampleRequest.kt`. Confirm each with `rg`.
- Row, domain and study shapes stay separate types (`principles.md` §7). `DefaultFlashcardRepository.kt` does not change: ticket 27 owns it.

Trap: the comment above `mapFsrsCard` explains why `nextReviewAt` is not set to now. It moves with the rule.

## Acceptance
- [ ] First commit, green before the mapping changes: `:data` tests read a reviewed card and a never-reviewed card through each remaining query (`flashcardsToReviewByDeck`, `flashcardsToReviewAllDecks`, `flashcardWithExamples`) and assert every `FsrsCard` field, `productionSince` included. A never-reviewed card is `NEW` and due.
- [ ] `rg 'FlashcardRowMapping|CreateFlashcardReviewRequest' data/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: five detekt entries and one length entry leave, none is added.
- [ ] `rg 'lashcardsWithReview' data/src` prints nothing.
- [ ] `./gradlew :data:verifySqlDelightMigration` passes with no new `.sqm` or snapshot: only a query left.
- [ ] Existing tests keep their assertions.
- [ ] `scripts/check` green
