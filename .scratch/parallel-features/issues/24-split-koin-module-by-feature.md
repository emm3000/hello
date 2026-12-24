# 24: DI: one Koin module per feature

Status: ready-for-agent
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
- [ ] Before the first edit, a throwaway test prints each entry of `mappings` (index key, `single` or `factory`) for `repositoryModule` and `newModule`, sorted. The same list from `appModules` has an empty `diff`. The comments give the count and the diff command; the throwaway test is not committed.
- [ ] Definition bodies move unchanged: same arguments, `Dispatchers.IO`, `BuildConfig` branches and `bind`. Unused definitions stay and are listed in the comments.
- [ ] `KoinModulesTest` verifies `appModules` with the same `extraTypes`, and a new test loads them with `allowOverride(false)`. The new test fails when a definition is copied into a second module; the comments quote that red run.
- [ ] `rg 'newModule|NewModule' app docs/*.md .claude config ARCHITECTURE.md` prints nothing: the length entry and the three detekt entries leave, and none is added.
- [ ] `./gradlew :app:compileDebugAndroidTestKotlin` passes, run through `scripts/host`.
- [ ] Emulator: a cold start reaches Today; Capture, Library, a card, Edit, Study, Suggest, Decks, New deck, Store and Settings open; a captured word reaches Ready or its failure notice. `adb logcat` shows no Koin exception. Onboarding is checked only if reachable without wiping the app; otherwise list it as not run.
- [ ] `ARCHITECTURE.md` says where a definition goes, `.claude/skills/feature/SKILL.md` §Wiring names the feature's file and `appModules`, and the `SETTINGS`, `SUGGEST` and `ONBOARDING` `_CURRENT.md` name the new files.
- [ ] `scripts/check` green
