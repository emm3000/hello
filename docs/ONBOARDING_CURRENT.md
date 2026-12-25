# Current Onboarding

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | First-run onboarding (welcome screen + starter deck) |
| Source of Truth | No |
| Read this when | You need to understand what a fresh install sees before Today |
| Last verified | 2026-12-24 |

## Summary

On a fresh install the app opens on a single welcome screen instead of Today, and the local database is pre-populated with a small starter deck so the user never lands on an empty library. Both halves are independent: the welcome screen is gated by the `hasSeenWelcome` flag, the starter deck by its own `hasSeededStarterDeck` flag. Both flags live in `DataStore`, so the flow runs once per install and survives process death. Tapping "Start" also requests `POST_NOTIFICATIONS` on Android 13+ when notifications are not already enabled, so a fresh install sees the system permission prompt before landing on Today.

## Key files

- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingRoute.kt` (route + `OnboardingDestination`)
- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingScreen.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingViewModel.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingUiState.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingUiIntent.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/onboarding/OnboardingUiEffect.kt`
- `app/src/main/kotlin/com/emm/hello/startup/AppStartupCoordinator.kt` (gate + seeding)
- `app/src/main/kotlin/com/emm/hello/newfeatures/NewRoot.kt` (start destination)
- `app/src/main/kotlin/com/emm/hello/notifications/NotificationPermission.kt` (port, `isGranted()`)
- `app/src/main/kotlin/com/emm/hello/notifications/SystemNotificationPermission.kt` (impl over `NotificationManagerCompat.areNotificationsEnabled()`)
- `app/src/main/kotlin/com/emm/hello/notifications/PostNotificationsRequest.kt` (`requestPostNotificationsPermission`)

## :domain / :data dependencies

- `com.emm.domain.onboarding.OnboardingStateRepository` → `com.emm.data.onboarding.DataStoreOnboardingStateRepository`
- `com.emm.domain.seed.SeedDataInitializer` → `com.emm.data.seed.DefaultSeedDataInitializer`

## Startup gate

`AppStartupCoordinator.start()`:

1. `LocalIdentityInitializer.ensureReady()`
2. `SeedDataInitializer.ensureSeeded()`
3. on success emits `AppStartupState.Ready(hasSeenWelcome = onboardingStateRepository.hasSeenWelcome())`,
   then requeues any pending flashcard enrichment work via `FindPendingEnrichmentsUseCase` — unrelated
   to onboarding itself, but part of the same startup sequence
4. on failure emits `AppStartupState.Error`

`NewRoot` renders the loading/error screens for the first two states. On `Ready` it calls `AppNavigation(hasSeenWelcome)`, which picks the start key:

```
if (hasSeenWelcome) TodayRoute else OnboardingRoute
```

`hasSeenWelcome` is backed by `DataStore.hasSeenOnboarding`. Its setter writes synchronously with `edit(commit = true)`, so the flag is on disk before the app navigates away from onboarding; the other `DataStore` preferences still write asynchronously.

## Starter deck seeding

`DefaultSeedDataInitializer.ensureSeeded()` is flag-gated in every branch:

1. `dataStore.hasSeededStarterDeck` already `true` → return, do nothing.
2. Flag unset but decks already exist → do **not** seed. If there is only one deck, make it the default deck. Then set the flag.
3. Flag unset and no decks → new install; save the starter deck, make it the default deck, then set the flag.

The deck, its 8 cards and their examples are saved in one transaction, so a start that stops early leaves one of two states:

- Stopped while saving (a failure, the 5-second startup limit, the app killed): nothing is stored, and the next start seeds from scratch.
- Stopped after saving and before the flag: the deck is whole. The next start finds it as the only deck, makes it the default and sets the flag, with no second copy.

A starter deck that an older version left short stays as it is: nothing stored tells it apart from a deck whose cards the user deleted.

Details:

- The deck name comes from the app layer (`R.string.onboarding_seed_deck_name`, "First words"), injected as a `deckName` string in `di/shared/StartupModule.kt`, so `:data` stays free of Android resource lookups.
- The cards are written by `insertCardsWithExamples` (`FlashcardInsert.kt`), which the Store install also uses. It checks for cancellation before each card and stamps each card one millisecond after the previous one, because Library orders by creation time. Each card gets one `main` example and no `ReviewProjection`, so it starts in FSRS `NEW` state.
- The starter cards are English front / Spanish back with an English gloss, IPA, part of speech and an example sentence with its Spanish translation. They are deliberately not localized: the product targets Spanish speakers learning English.

## Screen

One static page, no pager: a `displaySmall` headline (`onboarding_headline`, "Save the words you meet."), a `bodyLarge` body in `inkMuted` (`onboarding_body`, "We'll make them stick.") and a full-width primary `HButton` (`onboarding_cta_start`, "Start").

## State

`OnboardingUiState` is a `data object` with no fields; the screen has nothing to remember.

## Intents

`OnboardingUiIntent`:

- `StartClicked` — the only CTA; calls `onboardingState.markWelcomeSeen()` first, before any permission request, so a process killed while the system dialog is up still relaunches on Today. Then checks `NotificationPermission.isGranted()`: granted → emits `NavigateToToday`; not granted → emits `RequestNotificationPermission`.
- `NotificationPermissionSettled` — sent by the `Route` when the system permission dialog closes. Only emits `NavigateToToday`; the flag was already written by `StartClicked`. It does so regardless of whether the permission was granted or denied; it does not re-read the permission port. The launcher's own `Boolean` result is ignored on purpose.

## Effects

`OnboardingUiEffect`:

- `NavigateToToday` — `navigator.replaceAll(TodayRoute)`, so onboarding cannot be reached again with back
- `RequestNotificationPermission` — the `Route` launches the system `POST_NOTIFICATIONS` prompt via `ActivityResultContracts.RequestPermission()` through `requestPostNotificationsPermission`; below Android 13 there is no prompt, so the `Route` dispatches `NotificationPermissionSettled` directly

## System back

Onboarding installs no `BackHandler`. It is the only entry on the back stack, so `NavDisplay` leaves its own back handler disabled and system back falls through to the activity, which finishes and closes the app. The welcome flag is not written, so the next launch opens onboarding again.

## Notification permission

The reminder is ON by default (see `docs/NOTIFICATIONS_CURRENT.md`), so gating the `POST_NOTIFICATIONS` prompt only behind the Settings toggle meant most users never saw it. Onboarding ties the request to a user action instead — tapping "Start" — and only once per install, since `markWelcomeSeen()` runs when "Start" is tapped, before the prompt appears.

A denial changes nothing persisted: no reminder preference is written by this flow. Settings shows the blocked row and offers the system-settings shortcut for the user to reconsider later — see `docs/SETTINGS_CURRENT.md`.

Existing installs that already saw onboarding are unaffected by this change; they still only get the prompt from the Settings toggle.

On devices below Android 13, `NotificationPermission.isGranted()` is normally `true` (no runtime permission exists), so `StartClicked` never emits `RequestNotificationPermission` there and no prompt appears.
