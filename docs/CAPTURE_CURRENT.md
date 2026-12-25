# Current Capture

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | `Capturar` flow (bare-word capture + background enrichment, plus the manual write-it-myself mode) |
| Source of Truth | No |
| Read this when | You need to understand how a word enters the app today and what happens to it after Save |
| Last verified | 2026-12-24 |

## Summary

`Capturar` is the only card-creation path. The user types or dictates one
English word, taps Save, and the card is written to `HelloDb` immediately with
`EnrichmentStatus.PENDING` and empty meaning/phonetic. A WorkManager job then
fills the card in through the AI backend. A **manual mode** sits behind the mode row
under the word field, which names the active mode and offers the other one: the
user writes the Spanish translation (required) and
optionally an English meaning, and Save writes the card straight to `HelloDb`
as `ENRICHED` — no AI, no network, no enrichment job — so it works offline and
is studiable immediately. The screen never shows a preview, never lets the user
edit the generated note. The target deck comes from `ObserveCaptureDecksUseCase`;
a "Saving to" picker appears only when the user has more than one deck of their
own, so decks installed from the Store never surface it. Editing the result is
`EDIT_FLASHCARD_CURRENT.md`.

## Key files

- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureRoute.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureScreen.kt` — the frame: header, order of the pieces, Save, snackbar
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureWordField.kt` — the word field and its mic
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureManualMode.kt` — the mode row and the manual fields
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureRecentList.kt` — the recent list and the highlight of a new capture
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureDeckPicker.kt` — the "Saving to" picker
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/FocusFieldOnError.kt` — focuses and reveals a field each time a save is rejected because of it
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureScreenPreview.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureViewModel.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureUiState.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureUiIntent.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/CaptureUiEffect.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/capture/EnrichmentFailureMessage.kt` — the message of a failed capture, by cause
- `app/src/main/kotlin/com/emm/hello/newfeatures/shared/InputProblemMessage.kt` — the message of a word the AI could not work with, shared with Card Detail
- `domain/src/main/kotlin/com/emm/domain/generation/EnrichmentFailure.kt`
- `domain/src/main/kotlin/com/emm/domain/generation/EnrichmentFailureCause.kt`
- `domain/src/main/kotlin/com/emm/domain/generation/GenerationRefusalCode.kt`
- `domain/src/main/kotlin/com/emm/domain/connectivity/ConnectivityRepository.kt`
- `data/src/main/kotlin/com/emm/data/connectivity/AndroidConnectivityRepository.kt`
- `app/src/main/kotlin/com/emm/hello/enrichment/FlashcardEnrichmentScheduler.kt`
- `app/src/main/kotlin/com/emm/hello/enrichment/FlashcardEnrichmentWorker.kt`
- `domain/src/main/kotlin/com/emm/domain/deck/ObserveCaptureDecksUseCase.kt` — the decks a word can be saved to, and the one it goes to
- `domain/src/main/kotlin/com/emm/domain/authoring/CaptureFlashcardUseCase.kt`
- `domain/src/main/kotlin/com/emm/domain/authoring/CreateManualFlashcardUseCase.kt`
- `domain/src/main/kotlin/com/emm/domain/authoring/EnrichCapturedFlashcardUseCase.kt`
- `domain/src/main/kotlin/com/emm/domain/flashcard/FlashcardEnrichmentRepository.kt` — the writes of a finished enrichment, each only on a card still `PENDING`

Entry points: `NewRoot` registers `CaptureRoute`; `Hoy` (the "Add a word"
button, present in both its session-ready and nothing-due layouts),
`Biblioteca` (`OpenCapture`) and `Study` (`NavigateToCapture`) all navigate
to it.

## State

`CaptureUiState` holds fourteen fields:

- `word: String` — the text field content
- `targetDeck: Deck?` and `decks: List<Deck>` — refreshed on every
  `ObserveCaptureDecksUseCase` emission, which reads the stored default deck
  again each time the decks change. `decks` are the capture candidates: the
  user's own decks, or every live deck when only Store installs
  (`curated-<id>`) exist. `targetDeck` is the stored default deck if it is a
  candidate, else the oldest candidate, else `null`
- `isDeckPickerOpen: Boolean` — the "Saving to" dropdown, shown only when
  `decks` has more than one entry
- `isSaving: Boolean` — true while `CaptureFlashcardUseCase` or
  `CreateManualFlashcardUseCase` runs; it blocks a second `Submit` but does
  not disable the text fields
- `savedCaptures: List<RecentCapture>` — the words saved in this ViewModel
  instance, newest first; each has `flashcardId`, `deckId`, `word`, `status:
  EnrichmentStatus` and a nullable `failure: EnrichmentFailure`
  (`cause: EnrichmentFailureCause`, `reason: String?`, both from
  `com.emm.domain.generation`; `failure` is set only while the card is
  `FAILED`). `deckId` starts as the target deck at save
  time. `deckId`, statuses and `failure` are refreshed from
  `LibraryRepository.observeLibrary()`, so a card flips from `PENDING` to
  `ENRICHED` / `FAILED` while the screen is open. `isDeleted` is true while the
  card is missing from that library, after a delete; Undo sets it back to
  false, unless the card's deck was deleted since. The list is not persisted
  and starts empty on every visit.
- `isOnline: Boolean` — mirrors `ConnectivityRepository.observeOnline()`,
  collected in `init`; defaults `true` and only changes the `PENDING` status
  label, never `canSubmit` or Save.
- `isManual: Boolean` — defaults `false`; `true` while the user is writing the
  card by hand instead of letting the AI fill it in. It survives a manual save.
- `translation: String` — the Spanish translation, required in manual mode
- `meaning: String` — the optional English meaning, manual mode only
- `wordErrorRes: Int?` — `@StringRes` shown as the word field's inline error;
  set to `capture_error_duplicate` on `DuplicateWordInDeck`, cleared by the
  next `WordChanged`
- `translationErrorRes: Int?` — `@StringRes` shown as the translation field's
  inline error; set to `capture_error_translation_required`, cleared by the
  next `TranslationChanged` or by switching to AI mode
- `wordRejectionCount: Int` and `translationRejectionCount: Int` — how many saves
  each field has rejected in this ViewModel instance. Each goes up together with
  its inline error, also when the same error is already on screen, and never
  goes down. The screen moves the focus when the number changes

Three values are computed, not stored:

- `canSubmit` — `word.isNotBlank() && targetDeck != null && !isSaving &&
  (!isManual || translation.isNotBlank())`
- `recentCaptures` — `savedCaptures` without the deleted ones; this is what the
  recent list shows
- `newestCaptureId` — the id of the newest of `savedCaptures`, deleted or not,
  so deleting it does not announce an older capture as new

`RecentCapture.failureReasonRes` is computed too: `null` unless the row is
`FAILED`, otherwise the one-line reason for `failure.cause` (a `FAILED` row
without a `failure` reads as `Technical`).

`RecentCapture` lives in `CaptureUiState.kt`.

## Intents

`CaptureUiIntent`:

- `WordChanged(word)` — replaces `word` and clears `wordErrorRes`. Also fired by the speech-to-text
  result, which overwrites the field rather than appending.
- `ManualModeSelected(isManual)` — sets `isManual` to the requested value.
  Selecting AI mode clears `translation`, `meaning` and `translationErrorRes`;
  `word` is left
  untouched. Selecting the mode that is already active changes nothing.
- `TranslationChanged(translation)` — replaces `translation` and clears
  `translationErrorRes`.
- `MeaningChanged(meaning)` — replaces `meaning`.
- `Submit` — fired by Save and by the keyboard Send action. Ignored silently
  while `isSaving`, with a blank `word` or with no `targetDeck`, so a double
  tap never saves twice. In manual mode a blank `translation` sets
  `translationErrorRes` and saves nothing (reachable through the Send key;
  Save stays disabled by `canSubmit`). Otherwise sets `isSaving` and branches
  on `isManual`. With `isManual = false` it calls
  `CaptureFlashcardUseCase(deckId, word)` (the use case's optional
  `translation` parameter is not passed; it defaults to `""`). On success:
  clears `word`, prepends a `RecentCapture` with `PENDING` and emits
  `EnqueueEnrichment([id])`. With `isManual = true` it calls
  `CreateManualFlashcardUseCase(deckId, word, translation, meaning)`, which
  writes the card as `ENRICHED`. On success: clears `word`, `translation` and
  `meaning`, keeps `isManual = true` and prepends a `RecentCapture` with
  `ENRICHED`; it emits no effect, so no worker and no network are involved.
  Neither success path shows a message: the new recent row is the
  confirmation. On `DomainValidationException`: `DuplicateWordInDeck` sets
  `wordErrorRes` and keeps `word`, `EmptyTranslation` sets
  `translationErrorRes`, `EmptyUserText` is ignored, anything else emits
  `ShowMessage(capture_error_generic)`; nothing is enqueued. Any other
  throwable logs and emits `ShowMessage(capture_error_generic)`.
- `RecentCaptureClicked(flashcardId)` — emits `OpenCard(cardId, deckId)` for
  that recent capture; ignored if the id is not in `recentCaptures`.
- `DeckPickerOpened` / `DeckPickerDismissed` — toggle `isDeckPickerOpen`.
- `DeckSelected(deckId)` — ignored unless the deck is among `decks`; otherwise
  stores it with `DefaultDeckSelectionRepository.setDefaultDeckId`, makes it
  `targetDeck` and closes the picker.

## Effects

`CaptureUiEffect`, collected in `CaptureDestination`:

- `ShowMessage(@StringRes messageRes)` — shown in the screen's own `SnackbarHost`
  (the `SnackbarHostState` is created in `CaptureDestination` and passed to
  `CaptureScreen`). Only transient errors use it; Capture shows no `Toast`.
- `EnqueueEnrichment(flashcardIds: List<String>)` — each id is passed to
  `FlashcardEnrichmentScheduler.enqueue(context, id)`.
- `OpenCard(cardId, deckId)` — `navigator.navigateTo(CardDetailRoute(cardId,
  deckId))`. The Capture ViewModel survives the round trip, so the recent list
  is still there on return.

### Enrichment pipeline

`FlashcardEnrichmentScheduler.enqueue` schedules one unique
`OneTimeWorkRequest` per card (`flashcard_enrichment_<id>`,
`ExistingWorkPolicy.KEEP`) with `NetworkType.CONNECTED` and exponential
backoff starting at 5 minutes. `KEEP` means a requeue of a card that already
has enrichment work pending or running (for example `AppStartupCoordinator`
requeuing every `PENDING` card on launch) never cancels an in-flight worker
whose HTTP request the backend may have already charged.

`FlashcardEnrichmentWorker` resolves `EnrichCapturedFlashcardUseCase` from
Koin, which reads the stored card and stops there unless it is `PENDING`.
It calls `FlashcardGenerationRepository.generateLearningNote` with the word and
`FlashcardInputType.Word`, validates the note and stores it through
`FlashcardEnrichmentRepository.saveNoteIfStillPending`: fields, prompt version,
examples and the `ENRICHED` status in one transaction, which first checks that
the card is still `PENDING` with the word that was sent. On a validation failure the use case
regenerates once, feeding the rejected issue codes back into the prompt,
before giving up. `EnrichmentRetryPolicy.shouldRetry` decides per error: a
`DomainValidationException`, `AmbiguousGenerationInputException`,
`AppCheckRejectedException` or `GenerationCreditsExhaustedException` is not
retried — the worker marks the card `FAILED` on the first attempt through
`FlashcardEnrichmentRepository.markFailedIfStillPending`; a `SessionExpiredException` or anything else
(timeout, 5xx, an unrecognized error) returns `Result.retry()` until
`MAX_ATTEMPTS = 3`, then also marks it `FAILED`. Every `FAILED` card stores a
typed `EnrichmentFailureCause` from `EnrichmentFailures.of`:
`AppCheckRejectedException` → `AppCheckRejected`,
`AmbiguousGenerationInputException` → `WordProblem` with its refusal code
(`Unintelligible` when the backend sent none), `GenerationCreditsExhaustedException`
→ `CreditsExhausted`, and `DomainValidationException` or anything else,
including a give-up after `MAX_ATTEMPTS`, → `Technical`. The cause is persisted
in `enrichmentFailureCode` (`technical`, `app_check_rejected`, `empty_input`,
`unintelligible`, `contradictory`, `unmappable`, `credits_exhausted`); a legacy
`FAILED` row with a `NULL` code reads as `Technical`. Nothing retries a
`FAILED` card automatically: `AppStartupCoordinator` requeues only `PENDING`
cards, and Capture has no retry control. A single card is retried from Card
Detail — see `CARD_DETAIL_CURRENT.md`.

A `PENDING` or `FAILED` card can also be completed by hand, by changing its
translation or its meaning from Edit Flashcard (`EDIT_FLASHCARD_CURRENT.md`). The
AI never writes on it after that, whenever the edit lands:

- **Before the work runs**: the work ends as a success without calling the AI.
- **While the AI is answering**: the answer is discarded, or the error ignored,
  and the work ends as a success. There is no retry, the card is not marked
  `FAILED` and no `enrichment_failed` event is sent.
- **Between the error and the `FAILED` status**: the status is not written, and
  the work ends the same way.

An edit that only corrects the word keeps the card `PENDING`. If the AI was
answering for the old word, that answer or error is dropped and the same work
asks again with the corrected one, which costs another credit.

An edit saved after the AI finished, from a form opened before, writes only the
fields the user changed.

A card can be deleted, and the delete undone, while its enrichment runs. The
whole note is stored in one transaction that refuses a deleted card with an
`IllegalStateException`, and a deleted card is never marked `FAILED`. An undone
card therefore comes back `PENDING` with the examples it had, and is enriched
again:

- An attempt that finds the card deleted makes the worker return
  `Result.retry()`, so the same work runs again after its backoff, at least 5
  minutes.
- When the work had already used its `MAX_ATTEMPTS`, `AppStartupCoordinator`
  requeues the card on the next launch. Until then it reads "Preparing…".

## Screen

Full-screen `cardMint` surface, no scaffold. The header and Save
live in `CaptureScreen.kt`; the other pieces name their file. Top to bottom:

- **Header** — `capture_title` ("Add a word") uppercased in `schibsted` 13 sp
  with wide tracking, and a text `HButton` `capture_done` ("Done") that calls
  `navigator::goBack`.
- **"Saving to" picker** (`CaptureDeckPicker.kt`) — rendered only when there is
  a `targetDeck` and `decks` has more than one entry: the `capture_deck_label`
  caption, the target deck's name and a down chevron. Tapping it opens a
  dropdown with the candidate decks, the target one checked.
- **Input row** (`CaptureWordField.kt`) — `HInput` (`HFieldVariant.Underline`, placeholder
  `capture_placeholder`, inline error from `wordErrorRes`; the field takes focus each time it rejects a
  save) plus a 44 dp
  `HIconButton` mic. Its IME action is `Send` (submits) in AI mode and `Next`
  (moves focus to the translation field) in manual mode. The mic icon is `Mic` while listening and `MicNone` otherwise.
- **Mode row** (`CaptureManualMode.kt`) — always rendered, in both modes and in the same position, with
  two fixed roles. At the leading edge, a `bodySmall` `inkSoft` caption
  naming the active mode: `capture_mode_ai_label` ("AI completes it") while
  `isManual` is false, `capture_mode_manual_label` ("You write it") while it is
  true. At the trailing edge, a text-variant `HButton` whose label is
  underlined semibold `labelLarge`, and which switches to the other mode:
  `capture_mode_manual_action` ("Write it myself") while `isManual` is false,
  `capture_mode_ai_action` ("Use AI") while it is true. Only the copy inside
  each role changes; the roles never swap. The action is disabled while
  `isSaving`.
- **Manual fields** (`CaptureManualMode.kt`) — rendered only while `isManual`: two single-line
  underline `HInput`s, the required `capture_manual_translation_label`
  ("Spanish translation", `ImeAction.Next` to the meaning field, inline error
  from `translationErrorRes`; the field takes focus each time it rejects a save)
  and the optional `capture_manual_meaning_label` ("Meaning in English
  (optional)", `ImeAction.Send`, submits). No text field is disabled while
  `isSaving`.
- **Recent list** (`CaptureRecentList.kt`) — rendered only when `recentCaptures` is non-empty: the
  `capture_recent_label` ("Your last:") caption, then one row per capture:
  the word in `titleMedium`, taking the remaining width and wrapping, then the
  `bodySmall` status label and a `KeyboardArrowRight` chevron, which never
  shrink. Every row, whatever its status, is clickable (at least the minimum
  interactive size) and fires `RecentCaptureClicked`, which opens Card Detail.
  Each row's content description is `capture_recent_row_description` (word
  and status). The newest row carries a polite live region, so TalkBack
  announces a save and its later status change, and when it appears after a
  save its background flashes the `hairline` token and fades out over 1.5 s. A `PENDING`
  card reads `capture_status_preparing` while `state.isOnline`, or
  `capture_status_waiting_for_connection` while offline; `ENRICHED` always
  reads `capture_status_ready` and `FAILED` always reads
  `capture_status_failed`. A `FAILED` row always renders a second line through
  the private `CaptureFailureMessage` composable in `CaptureRecentList.kt`, from
  `RecentCapture.failureReasonRes` (`EnrichmentFailureCause.captureReasonRes()`):
  `Technical` → `capture_failure_technical` ("Couldn't reach the AI."),
  `AppCheckRejected` → `capture_failure_app_check_rejected` ("AI isn't
  available on this device."), a `WordProblem` → `capture_failure_empty_input`,
  `capture_failure_unintelligible`, `capture_failure_contradictory` or
  `capture_failure_unmappable`, and `CreditsExhausted` →
  `capture_failure_credits_exhausted` ("Daily AI limit reached.", no time).
  The raw `failure.reason` is never shown. The row has no inline action;
  tapping it opens Card Detail, where the card can be retried.
- **Save** — full-width primary `HButton` `capture_save`, `enabled = canSubmit`,
  `isLoading = isSaving`.

After a successful save in either mode, focus returns to the word field and
the soft keyboard stays up. This is driven by `newestCaptureId`, not by an
effect; the id already present when the screen is composed (first visit or
return from Card Detail) is remembered, so neither steals focus.

The input, mode row and recent list are top-anchored in the space
between header and Save, so entering manual mode grows the block downward
instead of shifting what is already on screen.

With the keyboard open, the frame ends at the top of the keyboard, so Save
sits right above it and can be tapped without closing it. The header, the
"Saving to" picker and Save stay fixed; the block between them (input row, mode
row, manual fields and recent list) scrolls when it does not fit. The focused
field is scrolled into view, and a field that rejects a save is scrolled into
view together with its error text, every time, even when the same error was
already there. Coming back to the screen with an error still showing (from Card
Detail, for example) moves neither the focus nor the keyboard.

When the window is shorter than 480 dp, as on a phone in landscape, nothing
stays fixed: the header, the "Saving to" picker and Save scroll together with the
block, in the same order. That leaves the height above the keyboard to the
focused field and its error, and Save is reached by scrolling or with the
keyboard's Send key. The rule reads the window height, not the orientation, and
the keyboard does not change it.

Dictation uses `rememberSpeechToTextManager` with `Locale.US`. Tapping the mic
stops if listening, starts if `RECORD_AUDIO` is granted, otherwise launches the
permission request; a denial shows `mic_permission_denied` in the screen's own
snackbar, directly above Save and so above the keyboard; in a short window it
sits at the bottom of the scrolling area instead. STT errors and save
errors other than the inline ones are shown in the same snackbar.

The undo offer for a deleted card comes from the app root (`ARCHITECTURE.md`
§Undo after a delete). It sits above Save while Save is on
screen, and above the screen's own snackbar when both are visible.

All copy is English and comes from `capture_*` strings in
`app/src/main/res/values/strings.xml`.

## Not in scope / Related docs

- No default-deck checkbox, no hints, no difficulty, no
  preview, no quota warning, no in-screen editing of the generated note.
- Manual mode has no phonetic, no examples and no enrichment fallback: a card
  written by hand is never sent to the AI afterwards.
- Zero decks: `targetDeck` stays `null`, Save is disabled and no message
  explains why. Deleting the last deck is refused (`DECK_CURRENT.md`), so this
  state needs a database without any deck. Decks are managed in Settings → Mazos (`DECK_CURRENT.md`).
- Reading the enriched card: `CARD_DETAIL_CURRENT.md`.
- Editing the card after enrichment: `EDIT_FLASHCARD_CURRENT.md`.
- Where captures are listed and searched: `LIBRARY_CURRENT.md`.
- Home CTA that opens this screen: `TODAY_CURRENT.md`.
