# Current Onboarding

Last verified: 2026-12-24

## What it is for

On a new install, the app opens on a welcome screen with one button, "Start", and already has a small deck, "First words", so Library is not empty. "Start" also asks for the permission to show notifications, if the app does not have it.

## Start here

- `AppStartupCoordinator.kt`: what runs before the first screen.
- `DefaultSeedDataInitializer.kt`: when the starter deck is saved.
- `OnboardingViewModel.kt`: what "Start" does.

## Rules

The welcome screen and the starter deck do not depend on each other. Each has its own flag.

### The welcome screen

- "Start" stores the flag first, and only then asks for the permission. The flag is on disk before the app moves on (`commit`, not `apply`). So if the app is killed while the system's question is open, the next launch opens Today.
- The app goes to Today whether the user allows the notifications or not. A "no" changes no setting. Settings shows that they are blocked, and the way to allow them (`SETTINGS_CURRENT.md`).
- The question is asked here because the notifications are on by default. When only the switch in Settings asked, most users never saw it.
- Below Android 13 there is no such permission, so nothing is asked.
- After "Start", Back does not return to the welcome screen. Back on the welcome screen closes the app and does not store the flag, so the next launch shows it again.

### The starter deck

- **It is seeded only when its flag is not set and there are no decks.** A user who deletes it does not get it back.
- **The deck, its 8 cards and their examples are saved in one transaction** (ADR 0018). It becomes the default deck after that, and the flag is stored last. So a start that stops early leaves one of two states:
  - Stopped while saving, by a failure, by the 5-second limit of the startup or because the app was killed: nothing is stored, and the next start seeds from the beginning.
  - Stopped after saving, before the flag: the deck is whole. The next start makes it the default deck and stores the flag, without a second copy.
- If the flag is not set but there are decks, nothing is seeded. If there is only one deck, it becomes the default. The flag is stored either way.
- The cards are saved by `insertCardsWithExamples`, which the Store uses too. They are new cards, ready to study.
- The cards are English with a Spanish translation in every language of the phone, because the app is for Spanish speakers who learn English. Only the name of the deck is translated.

## Failures

- **The startup fails, or takes more than 5 seconds**: an error screen with "Retry", which runs the same steps again.

## Limits

- A starter deck that an old version saved only in part stays short.
- The flag of the welcome screen is read once, when the app's process starts. If the activity is closed after "Start" and opened again while that process is alive, the welcome screen shows again.
