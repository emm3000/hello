# 35: Data: readable deck edits and review writes

Status: ready-for-agent
Device: none
Blocked by: None
**Branch:** refactor/35-readable-deck-and-review-writes

Two writes are over a limit: `DefaultDeckRepository.update` (tags nested four levels deep) and `DefaultFlashcardReviewRepository.update` (three long column lists). Row 4: a mistake loses a deck's tags or a card's schedule, and no test covers editing tags today. No schema or query change. Read `LOCAL_FIRST.md`. One commit per repository, after the tests.
Decisions:
- "Find the tag or create it" is written twice in `DefaultDeckRepository`, in `create` and in `update`. It becomes one function.
- Recording the review event and saving the card's schedule become two named steps inside the same transaction.

Trap: each write stays in one transaction, and the `"__none__"` value and its comment stay, because SQLDelight rejects an empty `IN ()`.

## Acceptance
- [ ] First commit, tests only, green against the old code. Editing a deck: keeps a tag, adds a new one, adds one another deck already has without duplicating it, removes one, removes all, normalizes `" Travel "` to `travel`, and rejects a missing or deleted deck without writing.
- [ ] In the same commit, reviewing: a first review creates the schedule, a second one replaces every field, and each leaves one event. Cases `LocalOnlyLocalWritesIntegrationTest` already has are named in the comments, not repeated.
- [ ] A failure in the second step leaves neither the event nor the schedule. The comments say how the test forces it.
- [ ] Those tests pass unchanged after the refactor.
- [ ] `rg 'DefaultDeckRepository|DefaultFlashcardReviewRepository' data/detekt-baseline.xml` prints nothing: two entries leave, none is added.
- [ ] `git diff main -- data/src/main/sqldelight` is empty.
- [ ] Last commit, a rename: `FlashcardMappers.kt` only maps a stored review since ticket 34, so its function moves to `ReviewRowMapping.kt` beside the other review mapping, its test follows it, and an alias or overload with no caller leaves. `architecture.md` and `principles.md`, which cite the file as an example of a mapper, name one that exists.
- [ ] `scripts/check` green
