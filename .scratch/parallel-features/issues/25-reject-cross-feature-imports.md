# 25: Gate: a feature does not import another feature

Status: done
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
- [x] First commit: `InputProblem.messageRes` lives in `newfeatures/shared/InputProblemMessage.kt`, and `card` and `capture` import it from there. `captureReasonRes` stays in `capture`, its only user. Strings and behavior are unchanged.
- [x] Second commit: `scripts/feature-imports` exits 0 on the branch, reads tracked and untracked files, and has no list of features to maintain.
- [x] On throwaway files it exits 1 and prints file, line and what to do (move the shared piece to `newfeatures/shared`) for: a plain import, a wildcard, an alias, a fully qualified use, `shared` importing a feature, and a violation in a test. It passes a route, a `shared` import and an import of the file's own feature. The comments show each output.
- [x] With a violation in the tree `scripts/check` fails at `== imports`, before Gradle. `scripts/check --plan` prints `imports=true` for a change under `app/src/` or to the script, and `imports=false` for a docs-only change.
- [x] `.claude/rules/architecture.md` states the rule and names the script; `docs/CAPTURE_CURRENT.md` names the new file.
- [x] `.claude/rules/architecture.md` §MVI matches the code: `<Feature>Route` is the `NavKey` and `<Feature>Destination` obtains the ViewModel, collects state and consumes effects.
- [x] `scripts/check` green

## Comments

`scripts/feature-imports` exits 0 on the branch in 0.2 s, with the bash 3.2 of macOS.

Each case below was one throwaway `Throwaway.kt`, untracked and removed after its run. Every failing line ends with "Move the shared piece to newfeatures/shared; only a Route may be used from another feature.", cut here, and every failing run exits 1.

| Case | Output |
|---|---|
| Plain import | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:3: card uses capture.captureReasonRes.` |
| Wildcard | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.*.` |
| Alias (`captureReasonRes as reason`) | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.captureReasonRes.` |
| Alias to a Route name (`CaptureScreen as CaptureRoute`) | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.CaptureScreen.` |
| Fully qualified use | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.CaptureUiState.` |
| A route and a violation on one line | `app/src/main/kotlin/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.CaptureUiState.` |
| `shared` importing a feature | `app/src/main/kotlin/com/emm/hello/newfeatures/shared/Throwaway.kt:1: shared uses capture.CaptureUiState.` |
| Violation in `test` | `app/src/test/java/com/emm/hello/newfeatures/card/Throwaway.kt:1: card uses capture.CaptureViewModel.` |
| Violation in `androidTest` | `app/src/androidTest/java/com/emm/hello/newfeatures/settings/Throwaway.kt:1: settings uses capture.CaptureViewModel.` |
| A feature folder that did not exist | `app/src/main/kotlin/com/emm/hello/newfeatures/brandnew/Throwaway.kt:1: brandnew uses card.CardBody.` |
| Tracked file (`EnrichmentNotice.kt` with its old import) | `app/src/main/kotlin/com/emm/hello/newfeatures/card/EnrichmentNotice.kt:19: card uses capture.messageRes.` |
| A route (import and fully qualified), `shared`, its own feature, `NewRoot` | no output, exit 0 |
| `shared` importing a route | no output, exit 0 |

With a violation in the tree, `scripts/check` printed `== shell`, `== length`, `== imports`, the line above, and exited 1 without reaching `== gradle`.

`scripts/check --staged --plan`: `imports=true` with only a file under `app/src/` staged, `imports=true` with only `scripts/feature-imports` staged, `imports=false` with only `.claude/rules/architecture.md` staged.

Limit: the script reads names as text, line by line. A package name split across two lines is not seen.

Reading order:

1. `app/src/main/kotlin/com/emm/hello/newfeatures/shared/InputProblemMessage.kt`: the message both features use, moved without changes.
2. `app/src/main/kotlin/com/emm/hello/newfeatures/capture/EnrichmentFailureMessage.kt`: what stays in Capture.
3. `app/src/main/kotlin/com/emm/hello/newfeatures/card/EnrichmentNotice.kt`: one import changed.
4. `docs/CAPTURE_CURRENT.md`: names the new file.
5. `.claude/rules/architecture.md`: the rule, and the Route and Destination lines of the MVI contract.
6. `scripts/feature-imports`: the check.
7. `scripts/check`: the `imports` step.
