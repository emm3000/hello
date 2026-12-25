# 34: Data: a flashcard repository without the reads others need

Status: ready-for-agent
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
- [ ] `rg 'FlashcardRepository' domain/detekt-baseline.xml config/file-length-baseline.txt` prints nothing: one detekt entry and one length entry leave, none is added.
- [ ] `git diff main -- data/src/main/sqldelight` is empty.
- [ ] Test fakes lose the moved functions. Existing assertions stay, except `fetchByDeckId carries the recorded prompt version`, deleted with its function. The recent words tests move with their repository.
- [ ] A `:data` test covers the due count: due, not due yet, never reviewed, and not enriched. Skip a case an existing test already has, and name that test in the comments.
- [ ] Emulator: a cold start reaches Today, Study opens, Suggest opens, and a captured word is saved. `adb logcat` shows no Koin exception.
- [ ] `docs/` and `ARCHITECTURE.md` name no function that moved or left.
- [ ] The comment above `toFsrsCard` in `ReviewRowMapping.kt` says what the code does: a stored past date is kept as it is, and `FsrsCard.new` sets now for a card with no review. Today it says that now is never set.
- [ ] `scripts/check` green
