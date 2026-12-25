# 32: Notes: readable curated specs, note checks and test note

Status: ready-for-agent
Device: none
Blocked by: None
**Branch:** refactor/32-readable-learning-notes

Three places around `GeneratedLearningNote` are over a limit. Row 2, no behavior change, one commit each.
1. `data/curated/CuratedSpecs.kt` (311 lines) holds the three specs a deck author fills in and the code that turns them into notes. The specs stay; the `toNote` functions and their card builders move unchanged to `CuratedNotes.kt`.
2. `GeneratedLearningNoteCardsPolicy.validateCard` and `GeneratedLearningNoteCoreFieldsPolicy.collectIssues` (`:domain`). Conditions get names, and each field check takes one line.
3. `sampleWordNote` in `GeneratedLearningNoteFixture.kt`. The private copy in `GeneratedLearningNoteMapperTest` is identical, so it goes. `IsExactDuplicateGeneratedNoteUseCaseTest` uses the fixture with `copy` for the padded `"  RUN  "` and `"  correr "`.

Trap: the order of the issues is behavior, because callers show or log the list as it comes.

## Acceptance
- [ ] Before the policies change, tests assert the full ordered list of issue codes and fields: a note with every core field blank and no cards or checks; and cards that trigger each of the six card rules.
- [ ] `git diff --color-moved` shows the first commit as a move, visibility and imports aside. The tests in `data/src/test/kotlin/com/emm/data/curated/` pass unchanged.
- [ ] `rg 'GeneratedLearningNote|IsExactDuplicate' domain/detekt-baseline.xml` and `rg 'CuratedSpecs' config/file-length-baseline.txt` print nothing: five detekt entries and one length entry leave, none is added.
- [ ] The shorter private `sampleWordNote` copies in `domain/src/test/kotlin/com/emm/domain/generation/` stay; they break no limit.
- [ ] Existing assertions do not change.
- [ ] `scripts/check` green
