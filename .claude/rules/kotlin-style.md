---
paths:
  - "**/*.kt"
---

# Kotlin style rules

Readability is the goal these rules serve. When a rule and readability disagree, say so instead of silently picking one.

## Explicit types

Declare the type on every property and every local `val` / `var`.

| Case | Write |
|---|---|
| Local value | `val remaining: Int = quota.remainingToday()` |
| Property | `private val decks: StateFlow<List<Deck>> = ...` |
| Function return | `fun loadDeck(): Deck` — always, including single-expression functions |
| Abstraction matters | `val decks: List<Deck> = mutableListOf()` — declare the supertype, not `MutableList` |

Declare the **supertype** whenever the caller should depend on the abstraction rather than the concrete implementation: `List` over `MutableList`, `Flow` over `MutableStateFlow`, the interface over the implementation.

Omit the explicit type only when it would be pure noise:

- The right-hand side is a constructor call that already names the type: `val request = CreateDeckRequest(...)`. The IDE greys out the annotation because the type is already written on the line.
- Delegated properties where the delegate makes the annotation unwieldy: `val viewModel: StudyViewModel by viewModel()` is fine, but do not contort a `by remember` chain to satisfy this rule.
- Lambda parameters whose type is fixed by the receiver and obvious in context.

Primary constructor parameters always carry their type — Kotlin requires it.

## Comments

**Write none.** No KDoc, no `//`, no `/* */`, no section-header banners, no commented-out code.

The code is the explanation. If a line needs a comment to be understood, the fix is a better name or an extracted function with a name that says it — see `naming.md`.

Three exceptions survive, and only these:

1. **Why a non-obvious constraint exists.** The code can show *what* the value is, never *why* it was chosen. Existing example in `Color.kt`: `// NOTE: emberFaint uses 0.55 opacity (bumped from designer's 0.40 for WCAG AA).` Without it, someone "fixes" the value back and breaks accessibility.
2. **A warning of consequences.** A workaround, an ordering requirement, a known platform bug.
3. **An external reference.** A spec, a paper, a migration note the code cannot carry — for example why an FSRS constant has the value it has.

Never acceptable: restating what the code does, `// region`-style headers, `// maps the state`, dead code left commented, or a `TODO` committed without an owner and a reason.

When you delete code, delete it. Git has the history.

## Kotlin idioms

- Prefer `val`. Reach for `var` only when reassignment is the point.
- Prefer extension functions over utility classes and `object` holders.
- Prefer expression bodies for functions that are genuinely one expression, with the return type still declared.
- Prefer `sealed interface` over `enum` when the variants carry data.
- Use `require` / `check` in `init` to reject invalid state at construction — see `principles.md`, fail fast.

## Failures

- **An expected failure is a value.** When the caller has to react to it, the use case or repository returns a `sealed interface` that names each outcome, and the ViewModel matches it with an exhaustive `when`. `EnrichmentFailureCause` shows the shape.
- **A broken invariant throws**, through `require` or `check`.
- **`:data` translates technical exceptions once**, catching each by its specific type.
- **A catch-all belongs to a boundary**: a worker, the transport, startup, a ViewModel action. It rethrows `CancellationException` first. The function, never the class, carries `@Suppress("TooGenericExceptionCaught")`, and the line above says why this function may catch anything: what the user or the caller gets, and what would happen without it. `runCatching` swallows cancellation, so it stays in non-suspending code.

A ViewModel action is a boundary because an error nobody foresaw would close the app. Its catch-all shows the user a message; one the user never asked for, like `SuggestViewModel.markSeen`, only logs. `NewDeckViewModel.createDeck` shows the shape. An expected failure is still handled by name, before the catch-all.

## Limits

`config/detekt/detekt.yml` is the only source of thresholds, the same for every module, and `scripts/file-length` owns the limit on a production file's lines; this file copies no number. `scripts/check` runs both. The scope functions `also` / `apply` / `run` / `let` / `use` / `with` count as nesting, because chaining them is what produces callback hell here.

A finding is fixed by shape (`principles.md`, SLAP and flat control flow). A new `@Suppress` states its reason on the line above.

Two baselines hold what predates the limits, and entries only leave them:

- `<module>/detekt-baseline.xml`: delete the entry in the change that fixes its function. Regenerating the file to get a green gate hides the new finding.
- `config/file-length-baseline.txt`: a listed file may only shrink. Run `scripts/file-length --tighten` when it does.

detekt stays silent when a baselined function grows. That one is the reviewer's to catch.
