# 25: Gate: a feature does not import another feature

Status: ready-for-agent
Device: none
Blocked by: 22
**Branch:** chore/25-reject-cross-feature-imports

Row 3: `scripts/` and `.claude/`. Blocked by 22, which changes the `capture` package. Read `scripts/check` and `scripts/file-length`.
Today 18 imports cross features, `shared` aside: 17 are routes (15 in `main`, 2 in `test`) and stay. The other is `card/EnrichmentNotice.kt` importing `InputProblem.messageRes` from `capture/EnrichmentFailureMessage.kt`.
Decision: a script, `scripts/feature-imports`, run by a new `imports` step of `scripts/check`, like `scripts/file-length`. Detekt's `ForbiddenImport` cannot compare the importing package with the imported one, and a custom rule needs a new Gradle module; the repo has none. No baseline: the only exception leaves here.
Rule: a file under `newfeatures/<feature>/` in `main`, `test` or `androidTest` names another feature's package only for a type ending in `Route` (the `NavKey`). Everyone may import `shared`; `shared` imports no feature, routes aside. `NewRoot.kt`, `di/` and the rest of the app are outside the rule.

Traps:
- `newfeatures.NewRoot` is not in a feature: `SettingsScreenTest` imports it and must pass.
- A fully qualified name in the code, a wildcard and an `as` alias are the same dependency as an import.
- `capture/CaptureScreen.kt` has its own private `SpeechRecognitionError.messageRes`; it stays.

## Acceptance
- [ ] First commit: `InputProblem.messageRes` lives in `newfeatures/shared/InputProblemMessage.kt`, and `card` and `capture` import it from there. `captureReasonRes` stays in `capture`, its only user. Strings and behavior are unchanged.
- [ ] Second commit: `scripts/feature-imports` exits 0 on the branch, reads tracked and untracked files, and has no list of features to maintain.
- [ ] On throwaway files it exits 1 and prints file, line and what to do (move the shared piece to `newfeatures/shared`) for: a plain import, a wildcard, an alias, a fully qualified use, `shared` importing a feature, and a violation in a test. It passes a route, a `shared` import and an import of the file's own feature. The comments show each output.
- [ ] With a violation in the tree `scripts/check` fails at `== imports`, before Gradle. `scripts/check --plan` prints `imports=true` for a change under `app/src/` or to the script, and `imports=false` for a docs-only change.
- [ ] `.claude/rules/architecture.md` states the rule and names the script; `docs/CAPTURE_CURRENT.md` names the new file.
- [ ] `.claude/rules/architecture.md` §MVI matches the code: `<Feature>Route` is the `NavKey` and `<Feature>Destination` obtains the ViewModel, collects state and consumes effects.
- [ ] `scripts/check` green
