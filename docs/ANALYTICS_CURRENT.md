# Current Product Analytics

Last verified: 2026-12-24

## What it is for

The app records a few fixed events, so a test period shows how people use it. Release builds send them to Firebase Analytics. Debug builds only write them to logcat.

## Start here

- `ProductEvent.kt`: the events.
- `AnalyticsPayload.kt`: the name and the parameters each one is sent with.

## Rules

- **No event carries a word, a meaning, a translation or any other text the user types.** The parameters are only counts, modes, limits, ids of our own decks and causes of failure.
- **A new event, or a new parameter, also changes three texts outside the code**: the table below, `privacy-policy.md`, and the Data safety form in Play Console.
- The app does not collect the advertising ID. The manifest removes the three permissions the Analytics SDK would add (`AD_ID`, `ACCESS_ADSERVICES_AD_ID` and `ACCESS_ADSERVICES_ATTRIBUTION`), and sets `google_analytics_adid_collection_enabled` to `false`.
- Every event goes through `ProductAnalytics`. In debug builds the manifest also turns off the collection of Firebase, so its automatic events are not sent either. In release builds they are sent.
- An event is recorded after the action worked, not when the user asks for it. `extra_new_cards_requested` is the exception: it records the tap.

## Limits

- The place where the worker records `enrichment_failed` has no unit test. The names of its causes do (`AnalyticsPayloadTest`).
- No screen starts a study session for only one deck, so `scope` is always `"all"` today.

## Not in the code

### Events

This table backs the Data safety form in Play Console.

| Event | Params | Origin |
|---|---|---|
| `onboarding_completed` | none | `OnboardingViewModel.startLearning()`, right after the welcome flag is saved |
| `word_captured` | `mode`: `"ai"` or `"manual"` | `CaptureViewModel.saveForEnrichment()` / `saveWrittenCard()`, only after the card is saved |
| `study_session_completed` | `reviewed`, `knew`, `forgot` (Long); `scope`: `"all"` or `"deck"`; `extra`: `"true"` or `"false"` | `StudyViewModel.showNextCard()`, once when `sessionFinished` flips to true |
| `daily_new_card_limit_selected` | `limit` (Long, cards per day) | `SettingsViewModel.selectDailyNewCardLimit()`, after the limit is stored |
| `extra_new_cards_requested` | `source`: `"today"` or `"session_end"` | `TodayViewModel` and `StudyViewModel` on `StudyMoreClicked` |
| `curated_deck_installed` | `deck_id` (curated deck id, e.g. `spanish-traps`) | `StoreViewModel.install()`, only after the install succeeds |
| `enrichment_failed` | `cause`: `"technical"`, `"app_check_rejected"`, `"word_problem"` or `"credits_exhausted"` | `FlashcardEnrichmentWorker.giveUp()`, only when the card is marked failed |

Notes:

- `scope` is `"all"` when the session was opened with `StudyRoute.ALL_DUE_DECKS`, `"deck"` otherwise.
- `extra` is `"true"` when the finished session was loaded with extra new cards, either from the route (Today's "study more") or from the session-end "study more". It is a string so it reads as a dimension in reports.
- `cause` maps from the domain `EnrichmentFailureCause`; every `WordProblem` sub-reason reports as `"word_problem"`.

### Watching events on a debug build

```
adb logcat -s ProductAnalytics
```

Each line reads `<event name> <params map>`, for example `word_captured {mode=ai}`.
