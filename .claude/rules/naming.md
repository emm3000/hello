---
paths:
  - "**/*.kt"
---

# Naming rules

Three combined sources: Uncle Bob (Clean Code), official Kotlin, and professional Android practice. On conflict, that is the priority order.

## Uncle Bob, applied to Kotlin/Android

| Rule | Bad | Good |
|---|---|---|
| Name reveals intent | `d`, `data`, `tmp` | `deckId`, `filteredDecks`, `elapsedMs` |
| No disinformation | `deckList` (it's a `List`) | `decks` |
| Pronounceable | `genDtTmStmp` | `generatedAt` |
| Searchable (no magic literals) | `if (type == 2)` | `if (type == CardType.CLOZE)` |
| Classes: nouns | `DataProcessor`, `Manager` | `FlashcardRepository`, `DeckDetailViewModel` |
| Functions: verbs | `card()`, `data()` | `loadCard()`, `buildState()` |
| One word per concept | `getDeck` vs `retrieveDeck` | the verbs of §Reading data |
| No humor or jargon | `whack()`, `eatMyShorts()` | `delete()`, `clear()` |

A name that needs a comment to be understood is the wrong name. Rename it instead of explaining it — see `kotlin-style.md`, comments.

## Official Kotlin

- **Classes / objects / interfaces**: `PascalCase` — `DashboardViewModel`, `MviState`
- **Functions / properties**: `camelCase` — `loadDeck()`, `isLoading`
- **Constants** (`const val`, companion, top-level): `SCREAMING_SNAKE_CASE` — `SEARCH_DEBOUNCE_MS`
- **Packages**: `lowercase.nounderscores`
- **Backing properties**: `_` prefix + same name — `_state` / `state`
- **Lambdas**: use `it` only if the context is obvious in 2 lines or fewer; otherwise name the parameter
- Prefer `val` over `var`; prefer extension functions over utility classes

## Patterns by layer

| Type | Pattern | Examples |
|---|---|---|
| ViewModel | `<Feature>ViewModel` | `DashboardViewModel` |
| UseCase | `<Verb><Subject>UseCase` | `GetDecksUseCase`, `ScheduleFlashcardReviewUseCase` |
| Repository (interface) | `<Entity>Repository` | `DeckRepository`, `FlashcardReviewRepository` |
| Repository (impl) | `Default<Entity>Repository`, or `<Source><Entity>Repository` when the source tells it apart | `DefaultDeckRepository`, `DataStoreOnboardingStateRepository` |
| UiState | `<Feature>UiState` — data class, all fields `val` | `DashboardUiState` |
| UiIntent | `<Feature>UiIntent` — sealed interface, past tense or noun-verb | `QueryChanged`, `TagToggled`, `SaveClicked` |
| UiEffect | `<Feature>UiEffect` — sealed interface, describes the effect | `NavigateBack`, `ShowMessage` |
| Exposed Flow/StateFlow | name without the `Flow` suffix | `val decks: Flow<List<Deck>>`, not `decksFlow` |
| Booleans | `is`, `has`, `can`, `should` prefix, stated in the positive | `isLoading`, `hasSession`, `canSave`; `isReady`, not `isNotReady` |
| Quantities | carry their unit | `elapsedMs`, `intervalDays` |
| Callbacks in a Composable | `on` prefix | `onIntent`, `onClick`, `onDismiss` |
| Suspend fun | name it as if it were synchronous | `fetchById()`, not `fetchByIdSuspend()` |

## Reading data

The verb tells the reader what comes back:

| Verb | Returns |
|---|---|
| `observe…` | a `Flow` that keeps emitting |
| `fetch…` | `suspend`, one read |
| `find…` | `suspend`, one read that may find nothing |
| `get…` | a value at hand, no suspension |

Older names that break this, such as `DeckRepository.fetchAll(): Flow`, are renamed in their own change.

## Additional rules

- Write words out: `deckQueries`, not `dq`; `repository`, not `repo`; `context`, not `ctx`.
- A new class is named for its job. `Helper`, `Util`, `Manager`, an `Impl` suffix and a numbered variant (`deck2`) all hide it.

- `UiIntent` names describe **what the user did**, not what the ViewModel should do: `DeleteClicked`, not `TriggerDelete`.
- `UiEffect` describes **the resulting effect**, not the action: `NavigateBack`, not `GoBack`.
- A private ViewModel function takes the `handle` prefix only when it groups several sub-cases. If it does one thing, name it directly: `loadDeck()`, not `handleLoadDeck()`.
- Avoid redundant prefixes inside a scope: inside `DeckDetailViewModel`, `loadDeck()`, not `loadDeckDetail()`.
