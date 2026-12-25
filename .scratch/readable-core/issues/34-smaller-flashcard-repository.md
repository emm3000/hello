# 34: Data: a flashcard repository without the reads others need

Status: done
Device: emulator
Blocked by: 24, 27, 31
**Branch:** refactor/34-smaller-flashcard-repository

`FlashcardRepository` has 14 functions (limit: fewer than 10) and `DefaultFlashcardRepository.kt` 319 lines. Every test fake implements functions its test never calls. Row 3: Koin modules in `di/`. Blocked by 27 (same file), 31 (`FlashcardRowMapping.kt`) and 24 (`di/`).
Decisions:
- `fetchAll` and `fetchByDeckId` have no production caller. They go, with the mapping only they use: `toDomainSummary` and `FlashcardEntity.toDomain`. The queries `all` and `selectByDeck` stay: other tests read them.
- `fetchRecentWords` and `fetchAllWords` serve only suggestions. They move to `SavedWordsRepository` in `domain/suggestion/`, implemented in `data/suggestion/`.
- `countDueFlashcards` moves to `StudySessionRepository`, which already reads the due cards.
- Writes move nowhere and do not change, `syncExamples` and `populate` included.

Trap: Koin's `verify` does not check the constructor of a definition typed as an interface, so a wrong definition only fails on the device.

## Acceptance
- [x] `rg 'FlashcardRepository' domain/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: one detekt entry and one length entry leave, none is added.
- [x] `git diff main -- data/src/main/sqldelight` is empty.
- [x] Test fakes lose the moved functions. Existing assertions stay, except `fetchByDeckId carries the recorded prompt version`, deleted with its function. The recent words tests move with their repository.
- [x] A `:data` test covers the due count: due, not due yet, never reviewed, and not enriched. Skip a case an existing test already has, and name that test in the comments.
- [x] Emulator: a cold start reaches Today, Study opens, Suggest opens, and a captured word is saved. `adb logcat` shows no Koin exception.
- [x] `docs/` and `ARCHITECTURE.md` name no function that moved or left.
- [x] The comment above `toFsrsCard` in `ReviewRowMapping.kt` says what the code does: a stored past date is kept as it is, and `FsrsCard.new` sets now for a card with no review. Today it says that now is never set.
- [x] `scripts/check` green

## Comments

`FlashcardRepository` now has 9 functions and `DefaultFlashcardRepository.kt` 288 lines. No write changed.

Consumers of what moved, followed through the use cases before moving it:

- `fetchRecentWords` and `fetchAllWords`: `RefreshSuggestedWordsUseCase` and `SuggestedWordFilter`. The Suggest screen uses both, and so does `DailyWordsWorker`, through `GlobalContext.get()`.
- `countDueFlashcards`: `CountDueFlashcardsUseCase`, which only `DueCardsReminderWorker` asks for, through `GlobalContext.get()`.
- `StudySessionRepository`: `GetStudySessionUseCase`, for the Study screen, and now also `CountDueFlashcardsUseCase`. With a worker as second consumer, its definition moved from `StudyModule.kt` to `StorageModule.kt`. `SavedWordsRepository` is defined there too, next to the other suggestion repositories.

Tests:

- New: `countDueFlashcards counts a card due now and leaves out one due a moment later`, in `DefaultStudySessionRepositoryTest`. Red run, with the function returning 0: `java.lang.AssertionError: expected:<1> but was:<0>`.
- Never reviewed and not enriched are skipped because `countDueFlashcards counts only enriched cards`, in `EnrichmentStatusDueQueryTest`, has both: its one counted card has no review, and its pending and failed cards are left out.
- `DefaultFlashcardRepositoryFetchRecentWordsTest` is now `DefaultSavedWordsRepositoryTest`, with the same assertions.

Checks:

- `rg 'FlashcardRepository' domain/detekt-baseline.xml config/file-length-baseline.txt`: prints nothing.
- `git diff main -- data/src/main/sqldelight`: empty.
- `rg` for the moved and removed functions in `docs/` and `ARCHITECTURE.md`: prints nothing.
- `scripts/check`: green on each commit.
- `hello-2`, build of `615a153f`: a cold start reached Today, Study opened on card 1 of 5, the captured word `lighthouse` was saved and enriched, and Suggest opened with six words. Suggest was opened with the extra that the daily words notification sends. `adb logcat` shows Koin starting 131 definitions and no Koin exception.
- Not run on the device: the two notification workers. `KoinModulesTest` checks that the constructor of `CountDueFlashcardsUseCase` can be filled, and the repository definitions they need were created by the Study and Suggest screens.

Evidence:

- `/Users/emm/AndroidStudioProjects/Hello-repository/.evidence/34-today-615a153f.png`
- `/Users/emm/AndroidStudioProjects/Hello-repository/.evidence/34-study-615a153f.png`
- `/Users/emm/AndroidStudioProjects/Hello-repository/.evidence/34-captured-615a153f.png`
- `/Users/emm/AndroidStudioProjects/Hello-repository/.evidence/34-suggest-615a153f.png`

Left as it is: `FlashcardMappers.kt` now only maps a stored review, so its name no longer fits. `architecture.md` and `principles.md` cite it by name, so a rename belongs to its own ticket.

Reading order:

1. `FlashcardRepository.kt`: the contract, now one card at a time and its writes.
2. `SavedWordsRepository.kt`: the two word reads that suggestions need.
3. `DefaultSavedWordsRepository.kt`: their implementation, moved without changes.
4. `StudySessionRepository.kt` and `DefaultStudySessionRepository.kt`: the session reads, now with the due count.
5. `DefaultFlashcardRepository.kt`: what is left after the reads moved.
6. `CountDueFlashcardsUseCase.kt`, `RefreshSuggestedWordsUseCase.kt` and `SuggestedWordFilter.kt`: the consumers, each on its new repository.
7. `StorageModule.kt` and `StudyModule.kt`: where the two repositories are defined.
8. `FlashcardRowMapping.kt` and `FlashcardMappers.kt`: the list mapping that left.
9. `ReviewRowMapping.kt`: the corrected comment.
10. `DefaultStudySessionRepositoryTest.kt` and `DefaultSavedWordsRepositoryTest.kt`: the new due count case and the moved word tests.
11. The other tests: fakes without the functions that left.
12. `domain/detekt-baseline.xml`, `config/file-length-baseline.txt` and `docs/SUGGEST_CURRENT.md`: two entries less, and the new repository name.
