# 37: Notes: drop the checks that cannot fail

Status: ready-for-agent
Device: none
Blocked by: 32
**Branch:** refactor/37-drop-unreachable-note-checks

`GeneratedLearningNoteCoreFieldsPolicy` checks that `Expression`, `IntendedMeaningEs` and `DefinitionEn` are not blank, but their constructors are private and `from` rejects blank text, so those three checks cannot fail. Ticket 32 could only test them by building the values with reflection. Found in its review. Row 2.

## Acceptance
- [ ] The comments show with path:line that no path builds one of the three with blank text: constructors, factories, serializers, database mappings, reflection in `main`. If one exists, stop and report it.
- [ ] The three checks leave the policy, and the reflection helper leaves `GeneratedLearningNoteCoreFieldsPolicyTest`, which still asserts the full ordered list of the remaining issues.
- [ ] `IssueCode.MissingExpression`, `MissingIntendedMeaning` and `MissingDefinition` leave too if `rg` finds no other use; otherwise the comments name the use.
- [ ] A test shows that each `from` rejects blank text; an existing one counts and is named in the comments.
- [ ] `isAnswerGivenAway` in `GeneratedLearningNoteCardsPolicy` becomes `promptMatchesAnswer`: the rule is equality, and the issue is `CardPromptMatchesAnswer`.
- [ ] `scripts/check` green
