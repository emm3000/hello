# 37: Notes: drop the checks that cannot fail

Status: done
Device: none
Blocked by: 32
**Branch:** refactor/37-drop-unreachable-note-checks

`GeneratedLearningNoteCoreFieldsPolicy` checks that `Expression`, `IntendedMeaningEs` and `DefinitionEn` are not blank, but their constructors are private and `from` rejects blank text, so those three checks cannot fail. Ticket 32 could only test them by building the values with reflection. Found in its review. Row 2.

## Acceptance
- [x] The comments show with path:line that no path builds one of the three with blank text: constructors, factories, serializers, database mappings, reflection in `main`. If one exists, stop and report it.
- [x] The three checks leave the policy, and the reflection helper leaves `GeneratedLearningNoteCoreFieldsPolicyTest`, which still asserts the full ordered list of the remaining issues.
- [x] `IssueCode.MissingExpression`, `MissingIntendedMeaning` and `MissingDefinition` leave too if `rg` finds no other use; otherwise the comments name the use.
- [x] A test shows that each `from` rejects blank text; an existing one counts and is named in the comments.
- [x] `isAnswerGivenAway` in `GeneratedLearningNoteCardsPolicy` becomes `promptMatchesAnswer`: the rule is equality, and the issue is `CardPromptMatchesAnswer`.
- [x] `scripts/check` green

## Comments

No behavior change. Two code commits: the checks and their codes, then the rename.

Why the three checks could not fail. Paths are under `domain/src/main/kotlin/com/emm/domain/` and `data/src/main/kotlin/com/emm/data/`:

- Constructors: private in `flashcard/Expression.kt:6`, `flashcard/IntendedMeaningEs.kt:6` and `flashcard/DefinitionEn.kt:6`. Each is called once, by `from` on line 12 of its file.
- Factories: `from` (line 12) trims and then requires text that is not empty (lines 20-24). `fromOrNull` (line 14) and the `to...` extension (line 18) both go through `from`.
  - One exception, found in review: `from` trims before it collapses `\s+`. Kotlin's `trim` keeps U+0085, but on Android `\s` can match it, so a text holding only U+0085 could become a single space. No realistic AI answer does that, and it stays as it is.
- Serializers: none of the three is `@Serializable`. The AI answer is read into `GeneratedLearningNoteDto`, which holds plain strings, and `flashcard/GeneratedLearningNoteResponseParser.kt:57-59` converts them with the extensions.
- Curated decks: `curated/CuratedNotes.kt:21-23`, `64-66` and `109-111` use the same extensions. These and the parser are the only places in `main` that build a `GeneratedLearningNote`; nothing in `main` copies one.
- Database: no column adapter or mapping builds any of the three. `flashcard/DefaultFlashcardDuplicateRepository.kt` only reads their text for a query.
- Reflection: none in `main` reaches these types. `rg` for `getMethod`, `forName`, `newInstance` and `box-impl` finds nothing there.

The issue codes. All three left:

- `MissingIntendedMeaning` and `MissingDefinition` had no use outside the policy and its test.
- `MissingExpression` had one: `ValidationResultTest` used it as a sample warning, where any code works. It now uses `MissingNoteId`, like the other samples in that file.
- Codes are sent to the AI as text (`remote/GenerateNoteRequestDto.kt:38`) and logged (`FlashcardEnrichmentWorker.kt:57` in `:app`), but only after a policy reports them. The server accepts any lowercase code (`supabase/functions/_shared/schema.ts:260`) and matches none by name. A stored enrichment failure keeps its cause, not the code (`EnrichmentFailures.kt:19` in `:app`).
- `supabase/functions/_shared/schema_test.ts:621` and `:674` still send `"missing_expression"` as sample text. The tests stay valid, and that folder is outside this ticket.

Tests that show each `from` rejects blank text, already there in `domain/src/test/kotlin/com/emm/domain/flashcard/`:

- `ExpressionTest`: `toExpression rejects blank input`
- `IntendedMeaningEsTest`: `toIntendedMeaningEs rejects blank input`
- `DefinitionEnTest`: `toDefinitionEn rejects blank input`

No new test and no red run, because no behavior changes. `collectIssues lists every missing core field in order` still asserts the full list, now six issues.

Reading order:

1. `domain/src/main/kotlin/com/emm/domain/generation/GeneratedLearningNoteCoreFieldsPolicy.kt`: the core fields a note can still be missing, in issue order.
2. `domain/src/main/kotlin/com/emm/domain/validation/ValidationResult.kt`: the list of issue codes, three shorter.
3. `domain/src/test/kotlin/com/emm/domain/generation/GeneratedLearningNoteCoreFieldsPolicyTest.kt`: the ordered list, with no reflection.
4. `domain/src/test/kotlin/com/emm/domain/validation/ValidationResultTest.kt`: the changed sample code.
5. `domain/src/main/kotlin/com/emm/domain/generation/GeneratedLearningNoteCardsPolicy.kt`: `promptMatchesAnswer`, renamed only.

`scripts/check` was green on every commit.
