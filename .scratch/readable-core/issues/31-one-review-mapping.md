# 31: Data: map the review columns of a card once

Status: done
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
- [x] First commit, green before the mapping changes: `:data` tests read a reviewed card and a never-reviewed card through each remaining query (`flashcardsToReviewByDeck`, `flashcardsToReviewAllDecks`, `flashcardWithExamples`) and assert every `FsrsCard` field, `productionSince` included. A never-reviewed card is `NEW` and due.
- [x] `rg 'FlashcardRowMapping|CreateFlashcardReviewRequest' data/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: four detekt entries and one length entry leave, none is added.
- [x] `FlashcardWithReviewMappingTest` is named after what it reads now, the study session, and its KDoc about the deck detail crash leaves.
- [x] Existing tests keep their assertions.
- [x] `scripts/check` green

## Comments

`ReviewRowMapping.kt` now holds the whole path from stored review columns to an `FsrsCard`. The rule "a missing review column means a new card" exists once, in `ReviewColumns.toFsrsCard()`, and each `mapFsrsCard` overload only lists its columns. It is its own file because `FlashcardRowMapping.kt` was still 311 lines with the rule inside, over the limit of 300. `DefaultFlashcardRepository.kt` did not change.

After the guard, the rule reads each column with `checkNotNull` in place of the old `?: 0` defaults. Those defaults could never run, because the guard had already returned.

A never-reviewed card carries the id `empty-flashcard` in its `FsrsCard`, because the query has no review row to take an id from. This was already so and the tests now record it. It is harmless today: `StudyViewModel` passes the real `flashcardId` when it schedules the review.

Tests: these are characterization tests, green on the old mapping, so there is no red run of a missing behavior. To prove they catch a wrong column, `reps` was temporarily read from `lapses` in the old mapping. All three "reads every review column of a reviewed card" tests failed with an `AssertionError` (`DefaultFlashcardRepositoryFetchByIdTest.kt:61`, `DefaultStudySessionRepositoryTest.kt:134` and `:158`), and the change was undone.

Checks:

- The first commit holds only tests and passed `scripts/check` before the mapping changed.
- `rg 'FlashcardRowMapping|CreateFlashcardReviewRequest' data/detekt-baseline.xml config/file-length-baseline.txt`: prints nothing. Four detekt entries and one length entry left, none was added.
- `rg` for the three deleted `Create*Request` classes in `app`, `data`, `domain`, `config` and `docs`: prints nothing.
- `scripts/check`: green on each commit.

Reading order:

1. `ReviewRowMapping.kt`: how a stored review becomes an `FsrsCard`: the columns each row lists, then the rule.
2. `FlashcardRowMapping.kt`: the rest of the row mapping, without the review rule and the unused `toDomainSummary` overload.
3. `StoredReviewFixtures.kt`: a stored review with a different value in every column, and what a new and due card looks like.
4. `DefaultStudySessionRepositoryTest.kt`: the renamed `FlashcardWithReviewMappingTest`, with the new cases for the two study session queries.
5. `DefaultFlashcardRepositoryFetchByIdTest.kt`: the same two cases through `flashcardWithExamples`.
6. `CreateFlashcardReviewRequest.kt`, `CreateFlashcardRequest.kt`, `CreateExampleRequest.kt`: deleted, nothing used them.
7. `data/detekt-baseline.xml` and `config/file-length-baseline.txt`: the entries that left.
