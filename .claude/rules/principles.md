---
paths:
  - "**/*.kt"
---

# Design principles

Selected for what this project actually is: a single-developer, local-first, single-device Android app with no external consumers and no public API. Principles that pay off in a large team or a published library are not automatically worth their cost here.

When two principles collide, the order below decides.

## The reader comes first

AI writes most of this code; the owner reviews it by eye, with no AI at hand. That reader opens a file, knows what it is for, follows it top to bottom, and can tell where a new thing goes.

- **Reader-first test.** A name, a file's role or a placement that makes that reader hesitate is a defect, not a matter of taste. A review treats it as blocking.
- **One behavior, few files.** Following one behavior takes its own file plus the contracts it names. A split that sends the reader through a chain of small files fails the test as surely as a file that does everything.
- When a principle below and this reader disagree, the reader wins.

## 1. YAGNI — first, and not by accident

Do not build for a requirement that does not exist yet. No extension points for hypothetical variants, no configuration nobody sets, no abstraction with one implementation. The module seam is the exception: a repository interface in `:domain` has one implementation and stays, because it keeps `:domain` JVM-only.

This project's proven failure mode is overbuilding, not underbuilding. `docs/RESTRUCTURE_PLAN.md` records a seven-step creation wizard and a typed-answer flow, both built and then removed. Weigh every "we might need it later" against that history.

## 2. KISS

The simplest design that satisfies the requirement wins. Complexity has to buy something the reviewer can name.

## 3. Make illegal states unrepresentable

In Kotlin this buys more than most classic acronyms, and the codebase already does it. `DeckId`, `FlashcardId`, `Expression`, `DefinitionEn` and `IntendedMeaningEs` are `@JvmInline value class` with private constructors and factory validation. The compiler refuses to let a deck id land where a flashcard id belongs.

- Model identifiers and constrained strings as value classes, not raw `String`.
- Model mutually exclusive states as a `sealed interface`, not as a set of nullable flags. If two booleans can never both be true, they should not both exist.
- Never derive identity from displayed content. Two elements that render the same text are not the same element. Key shared state by an explicit id the caller owns, never by the text itself — content collides, and the collision stays invisible until the day two values happen to match. `TextToSpeechManager` keys the speaking utterance this way, so a screen can hold more than one speaker button.

## 4. Fail fast

An object that exists is valid. Validate in `init` with `require` and reject the construction otherwise — `FsrsCard` already does this for stability, difficulty, interval, reps, lapses and timestamp ordering.

Do not return a silently degraded object and let the caller discover the problem later.

## 5. SLAP and flat control flow

A function either orchestrates named steps or performs one step. Never both. This is the rule that most directly serves readability: `StudyScreen.kt` was 1712 lines before the restructure began.

A function reads top to bottom with its happy path at the lowest indentation:

- **Guards first.** Each precondition, refusal and empty case leaves at the top; the happy path comes last.
- **A branch that leaves stands alone.** After a branch that returns or throws, the code continues at the same indentation, with no `else`.
- **A closed set is matched exhaustively.** A `when` over a `sealed interface` or an enum, with no `else`, in place of an `if` chain.
- **A named step instead of nesting.** When nesting, or a chain of `also` / `apply` / `run` / `let`, hides the happy path, the inner block becomes a function named for what it does.

## 6. SOLID

| Letter | Status here | Test |
|---|---|---|
| **SRP** | Adopted. One reason to change per class. A ViewModel that also formats strings and also talks to two repositories has three. | Can you say what it does without "and"? |
| **ISP** | Adopted. Small, purpose-built interfaces. `AppCheckTokenProvider` exposes exactly `suspend fun token(): String`. | Does any caller receive a method it never uses? |
| **DIP** | Adopted, and it is the module seam. The domain declares the interface, the infrastructure implements it — see `architecture.md`. | Does `:domain` name anything from an outer layer? |
| **OCP** | Adopted **only after the second real variant appears**. Applied early it is YAGNI with a respectable name: an extension point for a variant that never arrives is dead complexity. Rule of three — duplicate twice, abstract on the third. | How many files does the next variant touch? |
| **LSP** | Low ceremony. Inheritance is rare here; sealed hierarchies and composition make it nearly moot. Do not build type hierarchies to satisfy it. | None needed. |

## 7. DRY — with the caveat that matters

DRY is about **one source of truth for a piece of knowledge**, not about code that looks alike.

In a layered architecture the two get confused constantly. A domain model, a SQLDelight row, an AI DTO and a `UiState` will often carry the same field names. Collapsing them "because DRY" couples the layers and destroys the architecture: a database schema change then reaches the UI directly.

Those four shapes change for different reasons, so they are not duplication. `FlashcardMappers.kt` and `DeckMappers.kt` exist precisely to keep them apart. Do not "fix" them.

Real DRY violations are duplicated **rules**: the same due-date calculation in two places, the same validation in three. Those get extracted.

## 8. Supporting principles

- **Composition over inheritance.** Idiomatic in Kotlin and required by Compose.
- **CQS.** A function either changes state or answers a question, never both. This maps onto MVI directly: intents command, state answers.
- **Tell, don't ask.** Give the domain model the behavior instead of pulling its fields out and deciding elsewhere.
- **Principle of least astonishment.** A reader should be able to guess what a name does and be right.

## Deliberately not adopted

- **Boy Scout Rule as usually stated.** It conflicts with the work-unit commit discipline: opportunistic cleanup pollutes the diff and makes the commit unreviewable. Cleanup is included only when required by the requested change, even inside a file already being edited. Other cleanup is a follow-up.
- **Law of Demeter as a law.** In Compose and MVI, reading `state.deck.name` is normal, and enforcing the law produces wrapper bloat. Treat it as a smell worth noticing, not a rule to obey.
- **Utility files** (`Utils.kt`, `Helpers.kt`). An extension lives beside the type or the feature it serves.
- **Comprehensive KDoc.** See `kotlin-style.md`. The code explains itself or it gets renamed.

## Patterns

Use a design pattern when it names a problem you actually have. Do not introduce one to demonstrate that you know it. A pattern applied without the problem is complexity with a nice label.

Already present and worth staying consistent with: Repository, Use Case (command object), Mapper, Factory (value class `invoke`), Observer (`Flow` / `StateFlow`).
