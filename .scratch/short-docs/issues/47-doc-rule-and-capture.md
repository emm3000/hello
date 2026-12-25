# 47: Docs: say only what the code cannot, starting with Capture

Status: done
Device: none
Blocked by: 45
**Branch:** docs/47-doc-rule-and-capture

The 14 `*_CURRENT.md` hold 2,337 lines, and much of that repeats the code: file lists, state fields, intents, effects, layout. 26 commits had to edit one of them on 2026-12-24. The owner asked for a balance on that day: shorter than today, without losing the rules or the reasons. Row 3: a judgment per line, and `.claude/`.
The rule, to be written once in `docs/README.md`:
- **Stays in a `*_CURRENT.md`**: what the screen is for in two or three lines; where to start reading, three files at most; the rules that span several files or that a reader would break by accident; the failure cases; the known limits.
- **Leaves**: what one file shows when it is opened: lists of files, fields, intents, effects, composables, strings, sizes, and the steps of one function.
- **Moves to an ADR**: a decision with a rejected alternative. An ADR says what was wanted, what was chosen, what was rejected and why, in 40 lines at most. It is not edited when the code changes; a new one replaces it.

## Acceptance
- [x] `docs/README.md` holds the rule above in its own words, in at most 15 lines, and nothing else repeats it. `docs-keeper.md` checks the rules, failures and limits of a doc against the code, no longer its lists, and points to the rule.
- [x] `CAPTURE_CURRENT.md` follows it. The target is about 100 lines; a rule is never dropped to reach it.
- [x] The comments have a table of every rule, failure case and limit the old Capture doc stated, with where each one is now: the doc, an ADR, or the file and test that already say it. A reviewer can check it line by line.
- [x] A statement the code contradicts is not carried over; the comments list it.
- [x] `rg` finds no link to a heading that no longer exists, in `docs/`, `.claude/`, `.scratch/` tickets that are not done, `ARCHITECTURE.md` and `CLAUDE.md`.
- [x] `scripts/check` green

## Comments

`CAPTURE_CURRENT.md` went from 356 lines to 95. Three decisions left it for ADRs 0010, 0011 and 0012.

### Where each rule, failure case and limit is now

"Doc" is the new `CAPTURE_CURRENT.md`, with its section. A test is named when it holds the rule. `VM` is `CaptureViewModel.kt` and `VMTest` is `CaptureViewModelTest`. Rows marked `file` left the doc because one file shows them.

**Saving**

| Old doc said | Now |
|---|---|
| The card is written at once as `PENDING`, with no meaning or phonetics | Doc, Saving; ADR 0010; `CaptureFlashcardUseCaseTest`: `invoke creates a pending flashcard from a bare word` |
| A background job then fills it in | Doc, What it is for |
| Manual mode writes `ENRICHED`: no AI, no network, no job, studied at once | Doc, Saving; `VMTest`: `manual submit creates an enriched card and emits nothing` |
| The translation is required, the meaning optional | Doc, Saving (translation); `CreateManualFlashcardUseCaseTest`: `invoke rejects a blank translation`, `invoke accepts a blank meaning` |
| A hand-written card is never sent to the AI afterwards | Doc, Saving |
| Offline only changes the `PENDING` label, never Save | Doc, Saving |
| `isSaving` blocks a second save but no text field | Doc, Saving; `VMTest`: `submit while a save is running is ignored` |
| The mode button is disabled while saving | file: `CaptureManualMode.kt`, `CaptureModeRow` |
| Submit is ignored with a blank word or no deck | file: `VM`, `handleSubmit`; `VMTest`: `submit with a blank word is ignored` |
| `canSubmit` conditions | file: `CaptureUiState.kt`; `VMTest`: `manual mode blocks submit until the translation is filled` |
| The new row is the confirmation, no success message | Doc, Saving; `VMTest`: `submit enqueues enrichment for the captured card and shows no message` |
| AI mode clears translation, meaning and their error, keeps the word | Doc, Saving; `VMTest`: `leaving manual mode clears the manual fields` |
| Selecting the active mode changes nothing | file: `VM`, `selectManualMode`; `VMTest`: `selecting manual mode again keeps the manual fields` |
| Manual mode survives a save | Doc, Saving; `VMTest`: `manual submit clears the fields and keeps manual mode` |
| Dictation overwrites the word | Doc, Saving |
| Dictation uses US English; the mic asks for its permission, starts or stops | file: `DictationState.kt` |

**Deck**

| Old doc said | Now |
|---|---|
| Candidates: the user's own decks, or every deck when only Store ones exist | Doc, Which deck; `ObserveCaptureDecksUseCaseTest`: the first two cases |
| Target: the stored default if it is a candidate, else the oldest | Doc, Which deck; same test: `a stored default outside the candidates falls back to the oldest candidate` |
| The default is read on every emission (ticket 33) | Doc, Which deck; same test: `after the default deck changes the next emission has the new target` |
| The picker needs more than one candidate | Doc, Which deck |
| Choosing a deck stores it, targets it and closes the picker; an unknown one is ignored | file: `VM`, `selectDeck`; `VMTest`: the three `selecting ... deck` cases |

**Recent list**

| Old doc said | Now |
|---|---|
| Newest first, not stored, empty on each visit | Doc, Recent list (this visit only); order: `VMTest`, `submit prepends a recent capture pending the word` |
| Survives the trip to Card Detail | Doc, Recent list |
| Status, failure and deck follow the library | Doc, Recent list; `VMTest`: the three `a library update ...` cases |
| A deleted card is hidden and Undo restores it, unless its deck was deleted | Doc, Recent list; `VMTest`: `a deleted card leaves the recent captures and undo brings it back in its place` |
| Deleting the newest does not announce an older one | Doc, Recent list; `VMTest`: `deleting the newest capture does not announce an older one as new` |
| Every row opens Card Detail; a hidden one opens nothing | Doc, Recent list (the tap); `VMTest`: `clicking a recent capture opens its card in its deck`, `clicking a capture whose card was deleted opens nothing` |
| The newest row is a live region for TalkBack | Doc, Recent list |
| The 1.5 s highlight; the row shape and its description | file: `CaptureRecentList.kt` |

**Focus and keyboard (tickets 19, 22 and 26)**

| Old doc said | Now |
|---|---|
| Focus follows the count of rejected saves, even for the same error | Doc, Focus and keyboard; `VMTest`: `saving the same duplicate twice counts two word rejections`, `submitting twice without a translation counts two translation rejections` |
| Coming back with an error moves neither focus nor keyboard | Doc, Focus and keyboard |
| The focused field is scrolled into view | Doc, Focus and keyboard |
| A rejected field is scrolled into view with its error | Doc, Focus and keyboard |
| After a save, focus on the word and keyboard open | Doc, Saving |
| A capture already in the list does not take the focus on return | Doc, Focus and keyboard |
| Save sits above the keyboard; the block between scrolls | Doc, Focus and keyboard |
| Under 480 dp nothing is fixed; it reads the height, not the orientation | Doc, Focus and keyboard |
| The keyboard does not change that height | file: `CaptureScreen.kt`, which reads the window size, not the space left |
| In a short window Save is reached by scrolling or with Send | Doc, Focus and keyboard (Save scrolls); Send: `CaptureWordField.kt`, `CaptureManualMode.kt` |
| Entering manual mode grows the block downward | file: `CaptureScreen.kt`, `CaptureInputsAndRecents` |
| Next and Send keys of each field | file: `CaptureWordField.kt`, `CaptureManualMode.kt` |
| The undo offer sits above Save and above the snackbar | Doc, Focus and keyboard; `ARCHITECTURE.md` §Undo after a delete |

**Enrichment (tickets 27, 38 and 45)**

| Old doc said | Now |
|---|---|
| One unique job per card, needs a connection | Doc, While the AI prepares the card |
| `KEEP`: a requeue never cancels a job in flight, which may be charged | Doc, same section; ADR 0011 |
| Every `PENDING` card is asked for again at launch | Doc, same section; `AppStartupCoordinatorTest`: `startup requeues the pending enrichments once ready` |
| The work stops unless the card is `PENDING` | Doc, same section; `HandEditDuringEnrichmentTest`: `a pending card completed by hand is never sent to the AI` |
| The whole note is one transaction that checks status and word | Doc, same section; same test: `a generated note that cannot be stored whole leaves the card as it was` |
| Hand edit before the work runs | Doc, same section; same test: `a pending card completed by hand is never sent to the AI` |
| Hand edit while the AI answers: answer or error dropped | Doc, same section; same test: `a card completed by hand while the AI answers keeps what the user wrote`, `a card completed by hand while the AI fails ends its work without an error` |
| Hand edit between the error and `FAILED` | Doc, same section; same test: `a card completed by hand before its failure is stored is not marked failed` |
| The work then ends as a success: no retry, no event | Doc, same section (the worker has no unit test) |
| Only the word corrected: stays `PENDING`, asked again, another credit | Doc, same section; same test: the three `word` cases |
| A form saved after the AI finished writes only what changed | Doc, same section; `EDIT_FLASHCARD_CURRENT.md` §Submit; `EditFlashcardSaveTest` |
| A write on a deleted card is refused, and it is never `FAILED` | Doc, same section; `EnrichmentOfDeletedCardTest`: `an enrichment that fails on a deleted card leaves it pending, to be enriched after undo` |
| An undone card is `PENDING` with its examples, and enriched again | Doc, same section; same test: `a card deleted while the AI answers keeps its earlier example, and is enriched again after undo` |
| Tried again after 5 minutes or more, or at the next launch | Doc, same section |
| It reads "Preparing…" until then | Doc, Limits |

**Failures**

| Old doc said | Now |
|---|---|
| Duplicate word: inline error, word kept | Doc, When a save fails; `VMTest`: `a duplicate word marks the word field, keeps the word and emits nothing` |
| Empty translation: inline error, reachable only with Send | Doc, When a save fails; `VMTest`: `manual submit without a translation marks the translation field` |
| Inline errors clear when the field changes | Doc, When a save fails; `VMTest`: `changing the word clears the duplicate error` |
| Any other error: a generic message, nothing enqueued | Doc, When a save fails; file: `VM`, `save` |
| `EmptyUserText` is ignored | file: `VM`, `showValidationFailure` |
| Dictation errors and a denied microphone use the same snackbar, above Save | Doc, When a save fails |
| In a short window the snackbar is at the bottom of the scrolling area | Doc, When a save fails |
| An invalid note is asked for once more with its issue codes | Doc, When the AI fails; `EnrichCapturedFlashcardUseCaseTest`: the two `invoke regenerates once ...` cases |
| Four errors are not retried; the rest are, 3 attempts, from 5 minutes | Doc, When the AI fails; `EnrichmentRetryPolicyTest` |
| Each error becomes a cause; the default is technical | Doc, When the AI fails; `EnrichmentFailuresTest` |
| A refusal without a code is `Unintelligible` | Doc, When the AI fails; same test: `an ambiguous input error without a code is stored as an unintelligible word` |
| The stored code of each cause | file: `EnrichmentFailureWire.kt`; `DefaultFlashcardRepositoryEnrichmentFailureTest`: `every cause is stored under its wire value and reads back as the same cause` |
| A `FAILED` row with no code, or no failure, reads as technical | Doc, When the AI fails; same test: `a legacy failed card without a code reads as a technical failure` |
| Status labels, online and offline | Doc, When the AI fails (offline); file: `CaptureRecentList.kt` |
| The message of each cause, and that the server's text is never shown | Doc, When the AI fails; the four word messages: `InputProblemMessage.kt` |
| Nothing retries a `FAILED` card by itself; retry is in Card Detail | Doc, When the AI fails; ADR 0012 |

**Limits**

| Old doc said | Now |
|---|---|
| No preview, no editing of the note, no credit warning | Doc, Limits; ADR 0010 |
| No default-deck checkbox, hints or difficulty | Dropped: controls of the removed wizard, nothing in the code refers to them |
| Hand-written cards have no phonetics or examples | Doc, Limits |
| No decks: Save disabled, nothing says why; the last deck cannot be deleted | Doc, Limits |

Added after the review: Edit and the AI's note do not check for a word the deck already has (Doc, Saving). `existsExpressionInDeck` has two callers, the two use cases that create a card, and no unique index covers the word.

The review also asked for a second reading of the short sentences. These promised more than the code does and were narrowed: the state of a card after Undo, the focus after a failed save, Save above the keyboard, a dropped answer for an old word, the fields an old form writes, and the second request after an invalid note.

Added, because it is true in the code and only the comments of ticket 38 said it: a word corrected in the milliseconds before `FAILED` is stored (Doc, Limits). `markFailedIfStillPending` checks the status, not the word.

Left with no row here, because they are lists and not rules: key files, entry points, the types of the state fields, intents and effects, string names, and the sizes and order of the layout.

### Statements the code contradicts, not carried over

- "The only card-creation path": Suggest also creates cards, through `CaptureFlashcardUseCase`, and Store installs create them too.
- Store decks "never surface" the picker: with two or more Store decks and none of the user's own, they are the candidates and the picker shows (`ObserveCaptureDecksUseCase`). The State section of the same doc said so.
- "All copy is English and comes from `values/strings.xml`": `values-es/strings.xml` has the Spanish copy.
- Asking again for a corrected word "costs another credit": a word already in the server's cache is free (`AI_BACKEND_CURRENT.md`). The doc now says it can.

Not a contradiction, only a choice of names: the old doc used `Hoy`, `Biblioteca` and `Mazos`, the labels in `values-es`. The new one uses the English names.

ADR 0001 says that Capture must offer a retry. The code moved it to Card Detail in `630936e9`. ADR 0012 replaces that sentence, and ADR 0001 has one line that says so.

### Sources of the ADRs

- 0010: `4c0bed8c`, `f82480ee`, and `docs/RESTRUCTURE_PLAN.md` as it was before `b5ce4d76`, which gives the reasons.
- 0011: `71c923ea` chose `REPLACE`, `24724ea1` went back to `KEEP`.
- 0012: `630936e9`.

### Also changed

- `docs/agents/domain.md` described what an ADR holds; it now points to `docs/README.md`.
- `ARCHITECTURE.md` and `EDIT_FLASHCARD_CURRENT.md` linked to §Enrichment pipeline; both now name the new heading.
- The table at the top of the doc is now one `Last verified` line: the rest was the same in every doc or is in the index of `docs/README.md`.

### Checks

- Every `§` link in `docs/`, `.claude/`, `ARCHITECTURE.md`, `CLAUDE.md` and the tickets that are not done names a heading that exists. `rg 'Enrichment pipeline'` finds only done tickets and this one.
- `scripts/check` green in the hook of each commit. No code changed, so nothing was run on a device.

### Reading order

1. `docs/README.md`: the rule.
2. `docs/CAPTURE_CURRENT.md`: the rule applied; the model for tickets 48 and 49.
3. `docs/adr/0010-saving-a-word-never-waits-for-the-ai.md`: why there is no preview.
4. `docs/adr/0011-asking-again-never-cancels-an-enrichment.md`: why the work is kept, not replaced.
5. `docs/adr/0012-a-failed-card-is-retried-alone-and-by-cause.md`: why the retry is in Card Detail.
6. `.claude/agents/docs-keeper.md`: what the agent checks now.
7. `docs/agents/domain.md`, `ARCHITECTURE.md`, `docs/EDIT_FLASHCARD_CURRENT.md`: one pointer each.
