# 08: Study: remove the unreachable flashcardWithReview query

Status: ready-for-agent
Device: none
Blocked by: None
**Branch:** refactor/08-remove-flashcard-with-review

Nothing calls `ObserveFlashcardsWithReviewUseCase`, and it is the only production caller of `StudySessionRepository.flashcardWithReview`. The method survives because `FlashcardWithReviewMappingTest` is the only coverage of the row mapping that the live session queries share.

## Acceptance
- [ ] `FlashcardWithReviewMappingTest` covers the same mapping cases through a query the study session uses
- [ ] `rg 'ObserveFlashcardsWithReview|flashcardWithReview' app domain data --type kotlin` prints nothing
- [ ] `scripts/check` green
