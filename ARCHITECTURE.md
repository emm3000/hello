# Current Architecture

| Field | Value |
|---|---|
| Status | Active |
| Role | Project technical structure |
| Source of Truth | Yes |
| Read this when | You need to understand modules, boundaries or current wiring |

## Stack

- Kotlin
- Jetpack Compose
- Koin
- SQLDelight (`HelloDb`)
- Supabase Edge Functions backend (supabase-kt `functions-kt`) for AI generation

## Toolchain

- Java 17
- AGP `9.2.1`
- Kotlin `2.4.0`
- compileSdk `37` / targetSdk `37` / minSdk `26`

## Modules

### `app`

- screens and navigation
- MVI viewmodels
- Koin wiring
- startup

### `data`

- concrete repositories
- local persistence with SQLDelight
- local install identity
- content generation via the Hello Supabase Edge Function backend

### `domain`

- models and use cases
- no Android
- no DB
- no network

## Dependencies

- `app -> data`
- `app -> domain`
- `data -> domain`

## Navigation

- Entry composable: `NewRoot` in `app/src/main/kotlin/com/emm/hello/newfeatures/NewRoot.kt`.
- Stack: Jetpack Navigation 3 (`NavDisplay`, `rememberNavBackStack`).
- Backstack wrapper: `Navigator` class (`app/.../navigation/Navigator.kt`).
- Transitions: horizontal slide (350ms) for push/pop/predictive-pop.
- Active routes: `OnboardingRoute`, `TodayRoute`, `StudyRoute(deckId: String? = null)` (`null` = study every due card across all decks), `CaptureRoute`, `LibraryRoute`, `SuggestRoute`, `DecksRoute`, `NewDeckRoute(deckId)`, `CardDetailRoute(cardId, deckId)`, `EditFlashcardRoute(cardId, deckId)`, `SettingsRoute`.
- Decorators: `rememberSaveableStateHolderNavEntryDecorator` + `rememberViewModelStoreNavEntryDecorator`.
- Startup gate: `NewRoot` observes `AppStartupViewModel` and shows loading/error before `AppNavigation`.

## Dependency injection

Koin modules live in `app/src/main/kotlin/com/emm/hello/di/`. `AppModules.kt` holds `appModules`, the only list of them; `App` and the tests load that list.

Where a definition goes depends on who uses it, followed through the use cases:

- **One feature uses it**: `di/<Feature>Module.kt`, one file per package of `newfeatures/` except `shared`. No feature file declares what another feature needs.
- **Several features use it, or `App`, `startup/` or a worker does**: `di/shared/`, in the file of its area.

| File in `di/shared/` | Holds |
|---|---|
| `AnalyticsModule.kt` | `ProductAnalytics` |
| `BackendModule.kt` | the Supabase client, the session, App Check, and the repositories that ask the AI |
| `CardCreationModule.kt` | saving a word as a card, enriching it, and validating what the AI returned |
| `DeviceModule.kt` | the clock, connectivity and text to speech |
| `NotificationsModule.kt` | the notification permission, the schedules, the syncs of them that `App` runs at start, and what the notification workers run |
| `StartupModule.kt` | `AppStartupCoordinator`, what it runs, its ViewModel, and the holder of the current activity |
| `StorageModule.kt` | the database, the preferences, the repositories over them that are shared, and `GetDecksUseCase` |
| `SuggestedWordsModule.kt` | reading and refreshing the suggested words, for the Suggest screen and the daily words notification |
| `UndoModule.kt` | the undo offer after a delete |

A definition that gains a second consumer moves from the feature's file to `di/shared/`. `KoinModulesTest` fails when two modules declare the same definition, but a definition repeated inside one module is replaced silently, and one that only a worker, `App` or `koinInject` asks for can go missing with the test still green.

## Undo after a delete

One owner, at the root: `UndoOfferHost` in `app/src/main/kotlin/com/emm/hello/newfeatures/shared/` wraps every screen from `NewRoot`, so the offer appears on whatever screen the user lands on.

- The screens that delete (`FlashcardDetailViewModel`, `EditFlashcardViewModel`, `NewDeckViewModel`) publish an `UndoEvent` to `UndoEventHolder`. No landing screen takes part.
- `UndoOfferViewModel` is the only collector. It keeps the offers in order in `UndoOfferUiState.pendingOffers`, shows one at a time, and restores through `RestoreFlashcardUseCase` or `RestoreDeckUseCase`. A failed restore shows a `Toast`: `error_restore_card` or `error_restore_deck`.
- The offer is a snackbar, "Card deleted" or "Deck \"X\" deleted" with "Undo", for 10 seconds (longer when the accessibility settings ask for it). It follows the user between screens. A rotation shows it again; a process death while it is on screen loses it.
- After a process death, the host creates the ViewModel before the restored screen, so a delete made there is still offered.
- A card never sits alive in a deleted deck. `restoreFlashcard` and `restoreExamplesByFlashcard` in `Flashcard.sq` give the card and its examples the `deletedAt` of their deck: `NULL` when the deck is alive, the deck's own delete when the deck was deleted after the card. In that second case the undone card stays hidden, comes back if the deck is undone too, and goes with the deck if that offer expires. The deck's offer, next in the queue, is the only feedback.
- Undoing a deck brings back the cards that were alive when it was deleted, plus any card whose own delete was undone since. A card deleted earlier and never undone stays deleted.
- A deleted card gains nothing from an enrichment that finishes after the delete, so undo brings back only what the card had. A card whose enrichment was cut short comes back `PENDING` and is enriched again; `docs/CAPTURE_CURRENT.md` §While the AI prepares the card says when.
- Placement (`UndoOfferPlacement.kt`): the offer rests at the bottom of the window, above the keyboard. A screen marks what the offer must not cover with `Modifier.undoOfferStaysAbove()`, and the host places the offer directly above any marked area it would cover. Today, Study, Capture and Suggest mark their bottom actions; Library, Decks and the error, offline and empty states of Suggest mark the buttons in their content; Capture and Settings mark their own snackbar.

## Current startup

Current flow:

`App -> Koin -> AppStartupCoordinator.start() -> LocalIdentityInitializer.ensureReady() -> SeedDataInitializer.ensureSeeded()`

Before Koin, `App.installAppCheck()` installs the Firebase App Check provider: the debug provider in `debug` builds, Play Integrity in `release`. The Hello backend enforces App Check on every Edge Function call, so each request carries an attestation token from `AppCheckTokenProvider`; the token is fetched lazily on the first AI call, never during startup.

On success the coordinator emits `AppStartupState.Ready(hasSeenWelcome)`, reading the flag from `OnboardingStateRepository.hasSeenWelcome()`; that flag decides whether `NewRoot` starts on `OnboardingRoute` or `TodayRoute`. On failure, or when both steps together exceed `STARTUP_TIMEOUT_MS` (5 s), it emits `AppStartupState.Error`; Retry on the error screen calls `start()` again.

There are no other mandatory product stages in startup, and none of them requires the network.

## AI generation

Every AI call goes through the Hello backend: the enrichment worker calls `SupabaseSessionInitializer.ensureSession()` for the anonymous session, then `AppCheckTokenProvider.token()` for the attestation token, then `SupabaseFunctionsTransport` posts through the supabase-kt `functions-kt` plugin to `/functions/v1/generate-note` with `Authorization`, `apikey` and `X-Firebase-AppCheck` headers. `FunctionsReplyMapper` turns the response into a domain result: `200` parses to the existing note/suggestion shape, `401` throws `AppCheckRejectedException`, `402` throws `GenerationCreditsExhaustedException`, `400` throws `IllegalArgumentException`, and any `5xx` throws `IOException`, retried by WorkManager's existing backoff. Firebase stays in the app only for App Check, Crashlytics and Analytics.

## Current persistence

- `HelloDb` is the source of truth
- decks, flashcards and reviews are read from local state
- `DefaultFlashcardReviewRepository` persists `ReviewEvent` and `ReviewProjection`

### SQLDelight migrations

- Current schema version is **9**. Snapshots live in `data/src/main/sqldelight/databases/`, one `N.db` per version from `1.db` to `9.db`. All of them stay committed.
- Migrations live next to the `.sq` files in `data/src/main/sqldelight/com/emm/data/`: `N.sqm` migrates `v(N)` -> `v(N+1)`. Every one is additive; each has a unit test under `data/src/test/kotlin/com/emm/data/migration/` that builds schema `N` by hand, inserts legacy rows and migrates to the current version.
- `verifyMigrations = true` in `data/build.gradle.kts` replays every committed snapshot through the migrations that follow it and compares the result against the `.sq` files. It cannot notice a snapshot that was never written, so `checkSqlDelightSnapshots` runs before it and fails on any `N.sqm` without its `(N+1).db`. Both run locally and in CI through `:data:verifySqlDelightMigration`.
- Schema change policy, all in the same commit:
  1. Edit the `.sq` with the change.
  2. Create `data/src/main/sqldelight/com/emm/data/N.sqm` (where `N` is the current version before the bump) with idempotent SQL that migrates `v(N)` -> `v(N+1)`.
  3. Run `./gradlew :data:generateDebugHelloDbSchema` to produce `(N+1).db`.
  4. Add the migration test for `N.sqm`.
  5. Validate with `./gradlew :data:verifySqlDelightMigration`.
- Never delete previous `.db` files: they are the source for `verifyMigrations`.
- The rule that binds this on every schema edit is `.claude/rules/sqldelight.md`.

## Features relevant today

- capture is one field: `CaptureScreen` saves the word immediately and enrichment runs in the background, tracked as pending/failed
- a zero-due day can ask for a situation and ~6 candidate words to add, gated behind `BuildConfig.USE_CANNED_AI` (canned suggestions in debug, the Edge Function backend in release)
- study shows each due flashcard once: `StudySessionItem` is a 1:1 projection of `StudyFlashcard`
- one review per flashcard, scheduled with FSRS-6 and persisted the moment the card is graded

## Preserved seam

The only explicit seam for a possible return of the remote is local identity:

- `LocalIdentityInitializer`
- `LocalIdentityState`
- `deviceId`

## See also

- `LOCAL_FIRST.md`
- `docs/CAPTURE_CURRENT.md`
- `docs/STUDY_CURRENT.md`
