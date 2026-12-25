# 32: Notes: readable curated specs, note checks and test note

Status: done
Device: none
Blocked by: None
**Branch:** refactor/32-readable-learning-notes

Three places around `GeneratedLearningNote` are over a limit. Row 2, no behavior change, one commit each.
1. `data/curated/CuratedSpecs.kt` (311 lines) holds the three specs a deck author fills in and the code that turns them into notes. The specs stay; the `toNote` functions and their card builders move unchanged to `CuratedNotes.kt`.
2. `GeneratedLearningNoteCardsPolicy.validateCard` and `GeneratedLearningNoteCoreFieldsPolicy.collectIssues` (`:domain`). Conditions get names, and each field check takes one line.
3. `sampleWordNote` in `GeneratedLearningNoteFixture.kt`. The private copy in `GeneratedLearningNoteMapperTest` is identical, so it goes. `IsExactDuplicateGeneratedNoteUseCaseTest` uses the fixture with `copy` for the padded `"  RUN  "` and `"  correr "`.

Trap: the order of the issues is behavior, because callers show or log the list as it comes.

## Acceptance
- [x] Before the policies change, tests assert the full ordered list of issue codes and fields: a note with every core field blank and no cards or checks; and cards that trigger each of the six card rules.
- [x] `git diff --color-moved` shows the first commit as a move, visibility and imports aside. The tests in `data/src/test/kotlin/com/emm/data/curated/` pass unchanged.
- [x] `rg 'GeneratedLearningNote|IsExactDuplicate' domain/detekt-baseline.xml` and `rg 'CuratedSpecs' config/file-length-baseline.txt` print nothing: five detekt entries and one length entry leave, none is added.
- [x] The shorter private `sampleWordNote` copies in `domain/src/test/kotlin/com/emm/domain/generation/` stay; they break no limit.
- [x] Existing assertions do not change.
- [x] `scripts/check` green

## Comments

No behavior change. Four commits: the move, the ordered-list tests, the policies, the shared sample note. The tests have their own commit so that the gate ran them on the old policies first, where they passed.

Reading order:

1. `data/src/main/kotlin/com/emm/data/curated/CuratedSpecs.kt`: the three specs a deck author fills in, and nothing else.
2. `data/src/main/kotlin/com/emm/data/curated/CuratedNotes.kt`: turns each spec into a note and its cards. Moved unchanged; only the package line and one import that both files need show as new.
3. `GeneratedLearningNoteCoreFieldsPolicyTest.kt` and `GeneratedLearningNoteCardsPolicyTest.kt` (`domain/src/test/kotlin/com/emm/domain/generation/`): the full ordered lists of issues.
4. `GeneratedLearningNoteCoreFieldsPolicy.kt` (`domain/src/main/kotlin/com/emm/domain/generation/`): one line per required field, in issue order.
5. `GeneratedLearningNoteCardsPolicy.kt`, same folder: `cardErrors` and `cardWarnings` replace `validateCard`. Errors and warnings were already two separate lists, so each keeps its order.
6. `GeneratedLearningNoteFixture.kt` (`domain/src/test/kotlin/com/emm/domain/authoring/`): the one sample word note, then `IsExactDuplicateGeneratedNoteUseCaseTest.kt` and `GeneratedLearningNoteMapperTest.kt`, which use it.
7. `domain/detekt-baseline.xml` loses five entries and `config/file-length-baseline.txt` loses one.

New tests, green on the old policies and on the new ones; there was no red run because no behavior changes:

- `collectIssues lists every missing core field in order`
- `collectIssues lists the issues of each card in rule order`

Worth knowing: `Expression`, `IntendedMeaningEs` and `DefinitionEn` reject blank text when they are built, so the policy's checks on those three can never fail in the app. The test builds blank ones by reflection to pin all nine issues. The checks stay, since removing them is outside this ticket.

Checks: both `rg` searches of the acceptance list print nothing, `git diff main -- data/src/test` is empty, and `scripts/check` was green on every commit.
