# 08: Study: remove the unreachable flashcardWithReview query

Status: done
Device: none
Blocked by: 24
**Branch:** refactor/08-remove-flashcard-with-review

Nothing calls `ObserveFlashcardsWithReviewUseCase`, and it is the only production caller of `StudySessionRepository.flashcardWithReview`. The method survives because `FlashcardWithReviewMappingTest` is the only coverage of the row mapping that the live session queries share.

## Acceptance
- [x] `FlashcardWithReviewMappingTest` covers the same mapping cases through a query the study session uses
- [x] `rg 'ObserveFlashcardsWithReview|flashcardWithReview' app domain data --type kotlin` prints nothing
- [x] `scripts/check` green

## Comments

The six cases of `FlashcardWithReviewMappingTest` now read their cards with `sessionToday`, the query behind a deck study session. No assertion changed. All six passed before anything was deleted: their cards are either never reviewed or past due, so the due filter keeps them.

Removed with the use case and the repository method: the use case's own test, the Koin definition, the test fakes, and the `flashcardsWithReview` query. Without the query its row type no longer exists, so the three `FlashcardRowMapping.kt` overloads that took it (`toDomainSummary`, `toStudyFlashcard`, `mapFsrsCard`) had to leave too. The rest of that file is unchanged. No mention was left in `docs/`.

Ticket 31 lists part of this work. The query, those three overloads and one of its five detekt entries are already gone, and the length entry of `FlashcardRowMapping.kt` is now 347 lines.

Checks:

- `./gradlew :data:testDebugUnitTest --tests '*FlashcardWithReviewMappingTest'` before the deletion: 6 tests, 0 failures.
- `./gradlew :data:verifySqlDelightMigration`: successful. No `CREATE` statement changed, so there is no migration or snapshot.
- `rg 'ObserveFlashcardsWithReview|flashcardWithReview' app domain data --type kotlin`: prints nothing.
- `scripts/check`: green on each commit.

Reading order:

1. `FlashcardWithReviewMappingTest.kt`: the same mapping cases, read through the live session query.
2. `StudySessionRepository.kt`: the contract, now with the two session reads only.
3. `DefaultStudySessionRepository.kt`: its implementation, without the observed list.
4. `Flashcard.sq`: the removed query.
5. `FlashcardRowMapping.kt`: the three overloads for the removed row.
6. `StudyModule.kt`: the removed Koin definition.
7. `GetStudySessionUseCaseTest.kt` and `StudyViewModelTest.kt`: fakes without the removed method.
8. `data/detekt-baseline.xml` and `config/file-length-baseline.txt`: one entry less and one lower count.
