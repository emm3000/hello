# 24: DI: one Koin module per feature

Status: done
Device: emulator
Blocked by: 23
**Branch:** refactor/24-split-koin-module-by-feature

`di/NewModule.kt` registers every feature, so two features cannot change at once. Row 3: a Koin module in `di/`. Blocked by 23, which may change the restore definitions and `ARCHITECTURE.md`.
Decision: one `val <feature>Module: Module` in `di/<Feature>Module.kt` for each package of `newfeatures/` except `shared`. A definition goes to the feature that is its only consumer, followed through the use cases. One with several consumers, or used by `App`, `startup/` or a worker, goes to a shared file named after its area (storage, undo, startup, notifications). No feature file declares what another feature needs.
`di/AppModules.kt` holds the only list, `val appModules: List<Module>`, with `repositoryModule` in it. `App`, `KoinModulesTest`, `SettingsScreenTest` and `NavigationSmokeTest` load that list.

Traps:
- `KoinModulesTest` calls Koin's `verify`, which only prints an override and checks no constructor of a definition typed as an interface (`single<FlashcardRepository> { ... }`). It also misses a lost definition that only `koinInject` or `GlobalContext.get()` asks for.
- A key repeated inside one module is replaced silently. `DeckRepository` does this today with its own `bind`; that is one definition, not a defect.
- The gate does not compile `androidTest`. Both tests there load `newModule` without `repositoryModule` today.

## Acceptance
- [x] Before the first edit, a throwaway test prints each entry of `mappings` (index key, `single` or `factory`) for `repositoryModule` and `newModule`, sorted. The same list from `appModules` has an empty `diff`. The comments give the count and the diff command; the throwaway test is not committed.
- [x] Definition bodies move unchanged: same arguments, `Dispatchers.IO`, `BuildConfig` branches and `bind`. Unused definitions stay and are listed in the comments.
- [x] `KoinModulesTest` verifies `appModules` with the same `extraTypes`, and a new test loads them with `allowOverride(false)`. The new test fails when a definition is copied into a second module; the comments quote that red run.
- [x] `rg 'newModule|NewModule' app docs/*.md .claude config ARCHITECTURE.md` prints nothing: the length entry and the three detekt entries leave, and none is added.
- [x] `./gradlew :app:compileDebugAndroidTestKotlin` passes, run through `scripts/host`.
- [x] Emulator: a cold start reaches Today; Capture, Library, a card, Edit, Study, Suggest, Decks, New deck, Store and Settings open; a captured word reaches Ready or its failure notice. `adb logcat` shows no Koin exception. Onboarding is checked only if reachable without wiping the app; otherwise list it as not run.
- [x] `ARCHITECTURE.md` says where a definition goes, `.claude/skills/feature/SKILL.md` §Wiring names the feature's file and `appModules`, and the `SETTINGS`, `SUGGEST` and `ONBOARDING` `_CURRENT.md` name the new files.
- [x] `scripts/check` green

## Comments

**Inventory.** A throwaway test, not committed, wrote every entry of `mappings` as `index key` plus factory class, sorted. Before the first edit it read `repositoryModule` and `newModule`; after the split it read `appModules`. Both lists have 129 entries: 39 `single` and 90 `factory` (a `viewModel` is stored as a factory). `diff before.txt after.txt` prints nothing and exits 0.

**Placement.** A script followed the constructors from every `koinViewModel`, `koinInject` and `GlobalContext.get()` and compared the consumers of each definition with the file it is in. It could not trace four, checked by reading: the `ContentResolver` (only the two backup data sources), the `SupabaseClient`, the `SqlDriver`, and the unused definition below.

**Unused definitions, kept.** `ObserveFlashcardsWithReviewUseCase`, in `StudyModule.kt` because it reads `StudySessionRepository`. Nothing outside its own test uses it.

**New test.** `KoinModulesTest`, `no two app modules declare the same definition`. Red run with `UpdateFlashcardUseCase` copied from `CardModule.kt` into `CaptureModule.kt`, while the `verify` test stayed green:

```
org.koin.core.error.DefinitionOverrideException: Already existing definition for [Factory: 'com.emm.domain.flashcard.UpdateFlashcardUseCase'] at com.emm.domain.flashcard.UpdateFlashcardUseCase::_root_
```

**Names decided here.** `RepositoryModule.kt` held no repository: it had the Supabase client, the session, App Check, telemetry and analytics. By the orchestrator's instruction to rename a shared file whose name makes the reader hesitate, it is now `BackendModule.kt` and `AnalyticsModule.kt`, both in `appModules`. The shared files are in `di/shared/`, so `di/` lists only the features and `AppModules.kt`. `docs/ANALYTICS_CURRENT.md` names the new file.

**Checks.** `scripts/host ./gradlew :app:compileDebugAndroidTestKotlin` passes. `rg 'newModule|NewModule' app docs/*.md .claude config ARCHITECTURE.md` prints nothing. The length entry and the three detekt entries are gone and none was added. `scripts/check` is green in the commit hook.

**Emulator**, `hello-1`, the code of `92238bb9`. A cold start reached Today. Capture, Library, a card, Edit, Study, Suggest, Decks, New deck, Store and Settings opened with their content, and the speaker button on the card and in Study raised no error. The captured word "quagmire" went from "Preparing…" to "Ready" within 15 seconds. `adb logcat` has no Koin exception and no crash. Koin logs 131 definitions: these 129 and the two keys `androidContext` adds. Suggest was opened through the daily words notification's intent, not through the "get new words" buttons.

Not run: Onboarding, which only opens after wiping the app. The two `androidTest` classes were compiled, not run, because the connected test task uninstalls the app and its App Check token. No screen changed, so there is no before and after. The device keeps one graded card and the word "quagmire".

- `/Users/emm/AndroidStudioProjects/Hello-koin/.evidence/24-today.png`
- `/Users/emm/AndroidStudioProjects/Hello-koin/.evidence/24-capture-result.png`

**Reading order.** `di/` is `app/src/main/kotlin/com/emm/hello/di/`.
1. `ARCHITECTURE.md` §Dependency injection: where a definition goes, and what each shared file holds.
2. `di/AppModules.kt`: the only list of modules.
3. `di/CaptureModule.kt`, `CardModule.kt`, `DeckModule.kt`, `LibraryModule.kt`, `OnboardingModule.kt`, `SettingsModule.kt`, `StoreModule.kt`, `StudyModule.kt`, `SuggestModule.kt`, `TodayModule.kt`: what only that feature uses.
4. `di/shared/StorageModule.kt`: the database, the preferences and the shared repositories, with the three functions that open the database.
5. `di/shared/BackendModule.kt` and `AnalyticsModule.kt`: the old `RepositoryModule.kt`, plus the two repositories that ask the AI.
6. `di/shared/CardCreationModule.kt`, `SuggestedWordsModule.kt`, `NotificationsModule.kt`, `StartupModule.kt`, `UndoModule.kt`, `DeviceModule.kt`: the other shared areas.
7. `app/src/main/kotlin/com/emm/hello/App.kt`: loads `appModules`.
8. `app/src/test/java/com/emm/hello/di/KoinModulesTest.kt`: the new test for repeated definitions.
9. `SettingsScreenTest.kt`, `NavigationSmokeTest.kt` and `TestModule.kt` in `androidTest`: load the same list.
10. `app/detekt-baseline.xml` and `config/file-length-baseline.txt`: four entries gone.
11. `.claude/skills/feature/SKILL.md` and the Settings, Suggest, Onboarding and Analytics `_CURRENT.md`: the new file names.
