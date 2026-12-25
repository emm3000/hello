# 35: Data: readable deck edits and review writes

Status: done
Device: none
Blocked by: None
**Branch:** refactor/35-readable-deck-and-review-writes

Two writes are over a limit: `DefaultDeckRepository.update` (tags nested four levels deep) and `DefaultFlashcardReviewRepository.update` (three long column lists). Row 4: a mistake loses a deck's tags or a card's schedule, and no test covers editing tags today. No schema or query change. Read `LOCAL_FIRST.md`. One commit per repository, after the tests.
Decisions:
- "Find the tag or create it" is written twice in `DefaultDeckRepository`, in `create` and in `update`. It becomes one function.
- Recording the review event and saving the card's schedule become two named steps inside the same transaction.

Trap: each write stays in one transaction, and the `"__none__"` value and its comment stay, because SQLDelight rejects an empty `IN ()`.

## Acceptance
- [x] First commit, tests only, green against the old code. Editing a deck: keeps a tag, adds a new one, adds one another deck already has without duplicating it, removes one, removes all, normalizes `" Travel "` to `travel`, and rejects a missing or deleted deck without writing.
- [x] In the same commit, reviewing: a first review creates the schedule, a second one replaces every field, and each leaves one event. Cases `LocalOnlyLocalWritesIntegrationTest` already has are named in the comments, not repeated.
- [x] A failure in the second step leaves neither the event nor the schedule. The comments say how the test forces it.
- [x] Those tests pass unchanged after the refactor.
- [x] `rg 'DefaultDeckRepository|DefaultFlashcardReviewRepository' data/detekt-baseline.xml` prints nothing: two entries leave, none is added.
- [x] `git diff main -- data/src/main/sqldelight` is empty.
- [x] Last commit, a rename: `FlashcardMappers.kt` only maps a stored review since ticket 34, so its function moves to `ReviewRowMapping.kt` beside the other review mapping, its test follows it, and an alias or overload with no caller leaves. `architecture.md` and `principles.md`, which cite the file as an example of a mapper, name one that exists.
- [x] `scripts/check` green

## Comments

`DefaultDeckRepository.create` and `update` now find or create a tag through one function, `findOrCreateTagId`. `DefaultFlashcardReviewRepository.update` runs two named steps, `recordReviewEvent` and `saveSchedule`, inside the same transaction. No schema or query changed.

One simplification to look at: `update` no longer reads the tags the deck has now. `insertDeckTag` is an `INSERT OR IGNORE`, so linking a tag that is already linked changes nothing and the link keeps its date. The test that keeps a tag checks that date. The stored result is the same. The only difference is that editing a deck with no tags, and leaving it without tags, now also runs the delete, which finds nothing.

### Tests

They are characterization tests, green on the old code in their own commit. They run with foreign keys on, as the app does, so the event has to exist before the schedule that points to it.

- `DefaultDeckRepositoryTagsTest`, 11 tests. Besides the cases the ticket asks for: the new name and description, an edit that fails while adding a tag, and creating a deck with a tag another deck has, because `create` changed too.
- `DefaultFlashcardReviewRepositoryTest`, 4 tests. Each review compares the whole event and the whole schedule, with a different value in almost every column.

Already covered by `LocalOnlyLocalWritesIntegrationTest`, so not repeated as tests of their own:

- `local-only identity keeps deck flashcard and review writes fully local`: a GOOD review stores grade `GOOD` and rating 3. The new tests use AGAIN and EASY.
- `review repository round-trip preserves a non-null productionSince` and `review repository round-trip keeps productionSince null for a card that has not graduated`: reading a review back through `all()`.
- `deck creation with multiple tags persists tags and deck-tag relations`: creating a deck with new tags, normalized.

How a failure in the second step is forced: a SQLite trigger, `BEFORE UPDATE ON ReviewProjection`, raises an abort. The update is the last write of the review, so the event and the inserted schedule are already written when it fails, and only the transaction can take them back. The deck test does the same with a trigger on `DeckTag` inserts.

### Red runs

The old code was broken on purpose, one change at a time, and restored after each run. Every one of the 37 changes failed at least one test.

| Change to the old code | Test that failed | Assertion |
|---|---|---|
| deck `update` without its transaction | `an edit that fails while adding a tag leaves the deck and its tags as they were` | `expected:<Deck(id=edited-deck, name=Stored, ...)> but was:<Deck(id=edited-deck, name=Edited, ...)>` |
| no check that the deck exists | `editing a missing deck is rejected and writes nothing`, `editing a deleted deck is rejected and writes nothing` | `java.lang.AssertionError` on the exception type |
| name and description swapped | `editing a deck saves its new name and description` | `expected:<[Airport]> but was:<[Words for the gate]>` |
| every link removed, kept tags not added back | `editing a deck adds a tag that did not exist and keeps the old one` | `expected:<[travel, work]> but was:<[work]>` |
| every link removed and added again | `editing a deck keeps a tag it already had, with the date it was added` | `expected:<[1000]> but was:<[1798161821928]>` |
| links not removed when some stay | `editing a deck removes one tag from that deck only` | `expected:<[travel]> but was:<[travel, work]>` |
| links not removed when none stay | `editing a deck removes all its tags from that deck only` | `expected:<[]> but was:<[travel, work]>` |
| new links not added | `editing a deck adds a tag another deck has without duplicating it` | `expected:<[work]> but was:<[]>` |
| `update` does not normalize | `editing a deck saves a tag in lowercase and without outer spaces` | `expected:<[travel]> but was:<[ travel ]>` |
| `update` always writes a new tag | `editing a deck adds a tag another deck has without duplicating it` | `expected:<[work]> but was:<[]>` |
| `create` does not normalize | `creating a deck with a tag another deck has does not duplicate it` | `expected:<[travel]> but was:<[ travel ]>` |
| `create` always writes a new tag | `creating a deck with a tag another deck has does not duplicate it` | `expected:<[travel]> but was:<[]>` |
| review `update` without its transaction | `a first review whose schedule cannot be saved leaves no event and no schedule` | `expected:<[]> but was:<[ReviewEvent(eventId=3ac286a9-..., flashcardId=card-1, grade=AGAIN, ...)]>` |
| review `update` without its transaction | `a second review whose schedule cannot be saved leaves the first one as it was` | `expected:<[ReviewEvent(eventId=ddfce166-..., ...)]>`, the list had a second event |
| the schedule is never inserted | `a first review creates the schedule and leaves one event` | `expected:<ReviewProjection(flashcardId=card-1, ...)>`, there was no row |
| an existing schedule is not updated | `a second review replaces every field of the schedule and leaves its own event` | `expected:<ReviewProjection(flashcardId=card-1, lastReviewedAt=11000, ...)>`, the row of the first review was still there |
| no event is recorded | both review tests | `[SQLITE_CONSTRAINT_FOREIGNKEY] A foreign key constraint failed` |
| a wrong value in one column, 12 of the schedule update and 9 of the event, one run each | both review tests, in all 21 runs | the row did not match; for `sourceEventId`, the foreign key error above |

A wrong value in `insertReviewProjectionFullIfAbsent` cannot be seen, because the update that follows overwrites every column. That was already so.

### Checks

- `rg 'DefaultDeckRepository|DefaultFlashcardReviewRepository' data/detekt-baseline.xml`: prints nothing. Two entries left, none was added.
- `git diff main -- data/src/main/sqldelight`: empty.
- The two new test files are the same from their first commit to the last.
- `FlashcardMappers.kt` is gone. Its list overload had no caller, and the `FlashcardEntity` alias only had one test, which now names `Flashcard`. `architecture.md` and `principles.md` cite `FlashcardRowMapping.kt`.
- `scripts/check`: green on each commit.

### Reading order

1. `DefaultDeckRepositoryTagsTest.kt`: what editing a deck does to its tags.
2. `DefaultDeckRepository.kt`: `create`, `update`, and the three tag steps they use.
3. `DefaultFlashcardReviewRepositoryTest.kt`: what a review writes, and what is left when it fails.
4. `DefaultFlashcardReviewRepository.kt`: the review in two steps.
5. `ReviewRowMapping.kt`: every mapping of a stored review, now with the one from `FlashcardMappers.kt`.
6. `ReviewRowMappingTest.kt`: the renamed test.
7. `DefaultFlashcardRepositoryUpdateTest.kt`: one type name, without the alias.
8. `data/detekt-baseline.xml`: the two entries that left.
9. `.claude/rules/architecture.md` and `.claude/rules/principles.md`: the file name they cite.
