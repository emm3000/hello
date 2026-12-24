# Current Study

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | `Study` flow |
| Source of Truth | No |
| Read this when | You need to understand how the study session works today |
| Last verified | 2026-09-10 |

## Summary

The study session shows every due flashcard exactly once. Each `StudyFlashcard` maps to one `StudySessionItem`, the user reveals the back and grades it, and the review is scheduled with FSRS-6 and persisted on the spot. A card is asked in one of two directions: recognition (word → meaning) until it graduates, production (meaning → word) forever after. There is no start interstitial, no typed answer and no exit confirmation.

## Key files

- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyRoute.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyViewModel.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyScreen.kt` (the frame: background, header, card face state, haptics, back handling)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyStage.kt` (the stages and the rule that picks one)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyCanvas.kt` (what fills the middle in each stage)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyCard.kt` (the card, its animation and its two faces)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyActionDock.kt` (the bottom actions of each stage and the grade buttons)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyScreenPreview.kt` (previews)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyTop.kt` (private chrome)
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyUiState.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyUiIntent.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudyUiEffect.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/StudySessionItem.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/study/CardFace.kt`
- `domain/src/main/kotlin/com/emm/domain/study/GetStudySessionUseCase.kt` (ordering, the new-card budget, `StudySession`)
- `domain/src/main/kotlin/com/emm/domain/study/StudySession.kt` (`cards` + `heldBackNewCards`)
- `domain/src/main/kotlin/com/emm/domain/study/NewCardBudget.kt` (`EXTRA_NEW_CARDS_PER_REQUEST`, `extendedBy`)
- `domain/src/main/kotlin/com/emm/domain/study/DailyNewCardLimit.kt` (`TEN` / `TWENTY` / `THIRTY`, `DEFAULT = TEN`) and `DailyNewCardLimitRepository.kt` (port, implemented by `DataStoreDailyNewCardLimitRepository` in `:data`)
- `domain/src/main/kotlin/com/emm/domain/study/ScheduleFlashcardReviewUseCase.kt` (graduation rule)
- `app/src/main/kotlin/com/emm/hello/core/ui/HSpeakerButton.kt` (shared play/stop button, also used by `Card Detail`; replaces the former private `TtsFloatingButton`)
- `app/src/main/kotlin/com/emm/hello/core/audio/AudioState.kt` (moved out of `newfeatures/study/`; holds `speakingUtteranceId: String?` + `isTtsReady: Boolean`, exposes `isSpeaking(utteranceId)`)
- `app/src/main/kotlin/com/emm/hello/core/audio/TextToSpeechManager.kt`

## Session item

`StudySessionItem` is a 1:1 projection of `StudyFlashcard` onto the fields the card faces render:

- `flashcardId`, `review: FsrsCard`
- `word`, `phonetic`, `meaning`, `translation`
- `direction: StudyDirection` — `RECOGNITION` or `PRODUCTION`
- `usagePattern`, `irregularForms`
- `partOfSpeech`, `example`, `exampleTranslation`

`StudyFlashcard.toStudySessionItem()` builds it. `direction` is derived from the review: `PRODUCTION` when `review.productionSince != null`, otherwise `RECOGNITION`.

`StudySessionItem.cue` is a computed property: `translation`, or `meaning` when `translation` is blank. It is the Spanish-side text the faces render (the production prompt and the recognition answer), so a card without a translation still has something to ask and answer with.

`StudySessionItem.revealsWordOn(face: CardFace)` is true when the English word is visible on that face: always for `RECOGNITION`, only on `Back` for `PRODUCTION`.

The flashcard's generated study cards (`studyCards`) are not part of the session: a card with several generated study cards and a card with none are both one item and one grade.

## Graduation

`ScheduleFlashcardReviewUseCase` wraps `FsrsScheduler.schedule` and decides `productionSince`:

- if the card already has `productionSince`, it is kept as is
- otherwise, when the scheduled card is in `FsrsState.REVIEW` with `stability >= GRADUATION_STABILITY_DAYS` (`21.0`), `productionSince` becomes `scheduled.lastReviewedAt`
- otherwise it stays `null`

Once set, `productionSince` is never cleared: a graduated card is asked in production direction from the next session on, regardless of later grades.

## Current state

`StudyUiState` holds:

- `isLoading: Boolean = true` — session load in flight
- `loadError: StudyLoadError?` — `SessionLoadFailed`; distinguishes a failed read from a genuinely empty due queue
- `currentItem: StudySessionItem?`
- `reviewedCount` — cards graded so far
- `knewCount` — cards graded `HARD`, `GOOD` or `EASY`
- `forgotCount` — cards graded `AGAIN`
- `totalCount` — cards in the session (equals the due count Today shows)
- `sessionFinished` — true once the last card is graded and the session had at least one card
- `moreNewCards` — how many never-reviewed cards the next press of "Study N more" would introduce: `min(heldBackNewCards, EXTRA_NEW_CARDS_PER_REQUEST)`. Zero hides the action; any positive value is the number the label promises and the number the reloaded session delivers

## Session load

`StudyViewModel` is constructed with a `deckId: String` and an `extraNewCards: Int`. `StudyRoute.ALL_DUE_DECKS` (`"__all_due_decks__"`) is the sentinel Koin receives for the all-decks session; the viewmodel normalizes it back to `null`.

`StudyRoute(deckId, extraNewCards)` carries both: `StudyDestination` passes them to Koin as `parametersOf(deckId ?: ALL_DUE_DECKS, extraNewCards)`, and the viewmodel keeps the extra as `initialExtraNewCards`. `init` and `RetryLoad` both load with it, so a session opened from Today's "Study N more" arrives already extended and a failed load retries into the same session the user asked for. `StudyMoreClicked` is independent of it and always adds `EXTRA_NEW_CARDS_PER_REQUEST`.

`loadSession(extraNewCards: Int = 0)` (called from `init` and by `RetryLoad` with `0`, and by `StudyMoreClicked` with `EXTRA_NEW_CARDS_PER_REQUEST`):

- clears the queue and sets `isLoading = true`, `loadError = null`, `reviewedCount = 0`, `knewCount = 0`, `forgotCount = 0`, `sessionFinished = false`, `moreNewCards = 0`
- fetches via `GetStudySessionUseCase(deckId?.toDeckId(), extraNewCards)`, which reads `sessionTodayAllDecks()` when the target is `null` and `sessionToday(deckId)` otherwise, then orders and caps the result: due reviews first, never-reviewed (`FsrsState.NEW`) cards last, shuffled within each group, with at most the stored `DailyNewCardLimit` new cards per local calendar day. The limit is 10, 20 or 30, chosen in Settings and 10 by default; `GetStudySessionUseCase` reads it from `DailyNewCardLimitRepository` on every load and passes its `cards` to `NewCardBudget` as `dailyLimit`, and `extraNewCards` still extends it (see "Extending the daily allowance"). "Introduced today" is the number of distinct cards whose earliest `ReviewEvent` falls in today's `DayRange`; `NewCardBudget` turns it into the remaining allowance. The same budget drives Today's `cardsDueToday`, so the count on Today equals the session length.
- returns a `StudySession`, not a bare list: `cards` is the ordered queue, `heldBackNewCards` is how many due `NEW` cards the budget refused
- maps each `StudyFlashcard` in `session.cards` to one `StudySessionItem` and queues them in an `ArrayDeque`
- sets `totalCount` to the number of cards and `moreNewCards` to `minOf(session.heldBackNewCards, EXTRA_NEW_CARDS_PER_REQUEST)`
- shows the first card
- on any throwable (except `CancellationException`) logs and sets `loadError = SessionLoadFailed`

Due reviews are never held back or capped: the budget only gates `NEW` cards, so `heldBackNewCards` counts nothing else.

### Extending the daily allowance

`NewCardBudget.extendedBy(extra)` returns `copy(dailyLimit = introducedToday + extra)`, so the extended budget has `remaining == extra` no matter how many cards today already introduced — including an overspent day. `extra` must be non-negative. `GetStudySessionUseCase` extends the budget only when `extraNewCards > 0`, so the default call keeps the stored daily limit.

`StudyMoreClicked` reloads with `EXTRA_NEW_CARDS_PER_REQUEST` (10), so each press admits at most 10 more never-reviewed cards and can be pressed again while cards remain held back. When fewer than 10 are held back the extension still asks for 10, and the budget admits only what exists — which is why the label reads `moreNewCards`, not the constant: with 1 card held back the button says "Study 1 more" and the reloaded session is exactly `1 / 1`. The reload is a full `loadSession`, so it also resets the tallies and `sessionFinished` for the fresh batch.

## Grading and persistence

`ReviewAnswered(item, grade)`:

- schedules a new `FsrsCard` with `ScheduleFlashcardReviewUseCase(item.review, grade, item.flashcardId)` (see Graduation)
- persists it with `flashcardReviewRepository.update(newCard, grade)` — immediately, with the grade as given
- increments `reviewedCount`, plus `forgotCount` for `AGAIN` or `knewCount` for any other grade
- shows the next card

When there is no next card and the session had at least one card, `sessionFinished` is set to `true` in state. An empty session never finishes; it renders the empty state instead.

## Visual stages

`StudyUiState.stageOn(cardFace)` in `StudyStage.kt` resolves the `StudyStage` enum in this order:

1. `Loading` — `state.isLoading`
2. `Error` — `state.loadError != null`
3. `Done` — `state.sessionFinished`
4. `Empty` — no `currentItem`
5. `Recall` — card face is Front
6. `Grade` — card face is Back

`Loading` renders `StudyLoadingState()` (`HLoadingSpinner`), `Error` renders `StudyErrorState()` (`HEmptyState` with `study_error_headline` / `study_error_body`), `Empty` renders `StudyEmptyState(moreNewCards)` (`HEmptyState` with `study_empty_headline` "Nothing to review today." and, as body, `study_empty_body_more` when `moreNewCards > 0` or `study_empty_body` otherwise), `Done` renders `StudyDoneState()`.

While a card is on screen (`Recall` / `Grade`) the page background is one of `cardHues`, indexed by `reviewedCount` and animated between cards; every other stage uses `pageBackground`.

`StudyTop` shows the position (`study_position`, "3 / 10") and an `HProgressBar` only in `Recall` / `Grade`; both are hidden in the other stages. The X button (`exit_session_desc`) is always present.

## Card faces

The face is local `StudyScreen` state, reset to `Front` whenever `currentItem` changes. Tapping anywhere on the card toggles the face; the `Recall` dock also offers a "Show answer" button.

- **Front** (`FlashcardFront`): an uppercase prompt label, then the dominant text.
  - `RECOGNITION`: label `study_prompt_label` ("What does it mean?"), the English `word`, then `phonetic` if not blank.
  - `PRODUCTION`: label `study_prompt_production` ("How do you say it?"), the `cue`. No phonetic.
- **Back** (`FlashcardBack`, scrollable): a muted top line, the dominant answer, then reference.
  - `RECOGNITION`: top line is `word`, answer is `cue`.
  - `PRODUCTION`: top line is `cue`, answer is `word`, followed by `phonetic` if not blank.
  - Then, when `example` is not blank: the `example` with the first occurrence of `word` underlined (`underlineFirstMatch`), over a softer `exampleTranslation` if present.
  - Then a muted reference line joining `partOfSpeech`, `phonetic` (recognition only; production already showed it) and `meaning` with ` · `, skipping blanks. When `translation` is blank, `meaning` appears twice on the back: as the `cue` and in this line.
  - `usagePattern` and `irregularForms` are carried by the item but not rendered on either face.

## TTS

`StudyScreen` supplies an `HSpeakerButton` (the shared component in `app/src/main/kotlin/com/emm/hello/core/ui/HSpeakerButton.kt`, also used by `Card Detail`; the former private `TtsFloatingButton` is gone) into `StudyTop`'s `actions` slot only when the word is revealed: the stage is `Recall` or `Grade` and `currentItem.revealsWordOn(cardFace)` is true. In practice: any face for `RECOGNITION`, only `Back` for `PRODUCTION`. `StudyTop` renders it next to the X. It plays `currentItem.word` with utterance id `"study_word"` (a private const in `StudyScreen.kt`) through `TextToSpeechManager`, toggles to a stop icon while `audioState.isSpeaking("study_word")` is true, and is disabled until `audioState.isTtsReady`.

A `LaunchedEffect(revealedWord)` calls `onStopSpeech()` whenever the word stops being revealed: the face flips back to `Front` on a `PRODUCTION` card, the item changes, or the session leaves the card (`Done`, `Empty`, `Error`, `Loading`). Speech never outlives the word it belongs to.

## Action dock

`StudyActionDock` renders per stage, animated with `AnimatedContent`:

- `Loading` — nothing
- `Error` — full-width `HButton` Primary `study_error_retry` ("Retry") → `RetryLoad`
- `Empty` — full-width `HButton` Secondary `study_empty_create_card_cta` ("Add a word") → `CreateCardClicked`, preceded by a Primary `study_more_cta` ("Study N more") → `StudyMoreClicked` only when `moreNewCards > 0`
- `Recall` — full-width `HButton` Primary `study_recall_cta_reveal` ("Show answer") flips to `Back`, plus the muted hint `study_recall_hint` ("Try to recall it first.")
- `Grade` — `GradeActions`
- `Done` — full-width `HButton`s stacked: Primary `study_done_get_new_words` ("Get new words") → `GetNewWordsClicked`; then, only when `moreNewCards > 0`, Secondary `study_more_cta` ("Study N more") → `StudyMoreClicked`; Secondary `study_done_add_word` ("Add a word") → `CreateCardClicked`; Text `study_done_back` ("Back to Today") → `ExitClicked`

`StudyMoreButton(count, onClick, variant)` is the private composable behind both `study_more_cta` buttons; it formats the label with `count`, never with the constant.

### Grade buttons

`GradeActions` renders two buttons of equal width. Their anatomy is fixed by `.claude/rules/ui-components.md`, not chosen per screen.

- `GradeForgotButton` (`study_grade_forgot`, "Forgot") is transparent with a hairline `outline` border and fires `AGAIN`.
- `GradeKnewButton` (`study_grade_knew`, "Knew it") is filled with `ink` and fires `GOOD`; a long press fires `EASY` with `HapticFeedbackType.LongPress`.

Neither is red, green or accent. `HARD` is unreachable from the dock, and `EASY` has no button of its own. There is no swipe-to-grade.

## Done stage

`StudyDoneState` renders inline (no dialog): a full `HRing` with a check icon, the headline `study_done_title` ("Done for today.") and `study_done_stats` ("%1$d reviewed · %2$d knew it · %3$d to see again") filled with `reviewedCount`, `knewCount`, `forgotCount`. The dock above lists its three CTAs, plus "Study N more" when new cards are still held back.

## Navigation and exit

- the X button and system back both fire `ExitClicked`, which always emits `NavigateBack`. Every grade is already persisted, so leaving mid-session loses nothing and asks for no confirmation.
- `CreateCardClicked` emits `NavigateToCapture`; `StudyDestination` navigates to `CaptureRoute`
- `GetNewWordsClicked` emits `NavigateToSuggest`; `StudyDestination` navigates to `SuggestRoute`

## Current intents

`StudyUiIntent`:

- `CreateCardClicked` — emits `NavigateToCapture`
- `GetNewWordsClicked` — emits `NavigateToSuggest`
- `StudyMoreClicked` — re-runs `loadSession(EXTRA_NEW_CARDS_PER_REQUEST)`; stays on the screen, emits no effect
- `RetryLoad` — re-runs `loadSession(initialExtraNewCards)`, so a retry keeps the extra batch the route asked for
- `ExitClicked` — emits `NavigateBack`
- `ReviewAnswered(item, reviewGrade)` — schedules, persists, tallies, advances

## Current effects

`StudyUiEffect`:

- `NavigateBack`
- `NavigateToCapture`
- `NavigateToSuggest`

Session completion is state (`sessionFinished`), not an effect.
