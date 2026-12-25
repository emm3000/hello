# Current Decks

| Field | Value |
|---|---|
| Status | Active |
| Role | Factual feature reference |
| Scope | `Decks` and `New/Edit Deck` flows |
| Source of Truth | No |
| Read this when | You need to understand deck creation, editing and deletion |
| Last verified | 2026-12-24 |

## Summary

A deck is an optional grouping, not the axis the app is organised around, so
deck management lives in Settings → Organization → Decks rather than on the
daily path.

Two sibling flows on the `deck` feature:

- `Decks` lists the decks and opens the form.
- `New/Edit Deck` creates, renames and deletes, one screen and one viewmodel,
  distinguished by `DeckFormMode`.

`Deck Detail` no longer exists. A deck's card list is `Library` filtered by
that deck's chip — see `LIBRARY_CURRENT.md`.

## Key files

### Decks

- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksRoute.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksScreen.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksViewModel.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksUiState.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksUiIntent.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DecksUiEffect.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DeckRow.kt`

### New / Edit Deck

- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckRoute.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckScreen.kt` (the frame: top bar, headline, delete dialog)
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DeckForm.kt` (name, description, tags and Delete)
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckScreenPreview.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckViewModel.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckUiState.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckUiIntent.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/NewDeckUiEffect.kt`
- `app/src/main/kotlin/com/emm/hello/newfeatures/deck/DeckFormMode.kt` (`Create` / `Edit(deckId)`)

## Decks

### State

`DecksUiState`: `decks`, `isLoading`, and a computed `isEmpty` (loaded with
no decks).

### Loading

`GetDecksUseCase()` streams `deckWithFlashcardCount`; the first emission
clears `isLoading`.

### Intents

- `DeckOpened(deckId)` → emits `OpenDeckForm(deckId)`
- `CreateDeckRequested` → emits `OpenDeckForm(null)`
- `StoreRequested` → emits `OpenStore`

### Effects

`DecksUiEffect`:

- `OpenDeckForm(deckId?)` → `NewDeckRoute(deckId)`
- `OpenStore` → `StoreRoute` (see `STORE_CURRENT.md`)

### Layout

`HTopBar` with the title "Decks" and a storefront `HIconButton` action that
raises `StoreRequested`, a `DeckRow` per deck (an `HCard` with the
name in `titleLarge`, description in `bodyMedium`, card count and tags in
`metadata`), and a secondary "New deck" `HButton` at the end of the list.
Loading is a centered `HLoadingSpinner`; the `HEmptyState` offers the same
"New deck" action as its primary CTA.

## New / Edit Deck

### State

`NewDeckUiState`:

- `name`, `description`, `tags: List<String>` (normalized: lowercase + trim +
  distinct + non-blank)
- `isLoading`
- `formMode: DeckFormMode`
- `isDeleteConfirmationVisible`
- `hasOtherDecks` — observed from `DeckRepository.fetchAll()` in edit mode;
  true when any live deck other than the edited one exists
- `isValid` (computed): `name` not blank
- `canDelete` (computed): edit mode, not loading and `hasOtherDecks`, so the
  last deck shows no delete action

### Loading

Only in `DeckFormMode.Edit`: `DeckRepository.fetchById(deckId).first()`
populates `name`, `description` and `tags`. A null result or a failure clears
`isLoading` and emits `ShowMessage(error_load_deck)`.

### Intents

- `NameChanged`, `DescriptionChanged`, `TagsChanged` (normalizes before state)
- `Submit` — short-circuits on `!isValid || isLoading`
- `DeleteDeck` — opens the confirmation
- `ConfirmDeleteDeck` — soft deletes
- `DismissDeleteDeck` — closes the confirmation

### Submit

- `Create` → `DeckRepository.create(CreateDeckInput(...))` → reset +
  `ShowMessage(deck_created_message)` + `NavigateBack`
- `Edit` → `UpdateDeckUseCase(UpdateDeckInput(...))` →
  `ShowMessage(deck_updated_message)` + `NavigateBack`

A failure in either branch clears `isLoading` and emits
`ShowMessage(error_create_deck)` / `ShowMessage(error_update_deck)`.

### Delete

`ConfirmDeleteDeck` returns early unless `formMode is DeckFormMode.Edit`, so a
confirm in create mode never reaches the repository. Otherwise it calls
`SoftDeleteDeckUseCase`, which throws `LastDeckDeletionException` when the
deck is the only live one (surfaced as the generic delete error), emits `UndoEvent.DeckDeleted` to `UndoEventHolder`
with the returned timestamp, and emits `DeckDeleted` so the route navigates
back to Decks. The app root shows the undo offer and restores the deck
(`ARCHITECTURE.md` §Undo after a delete).

`Deck.sq` cascades the soft delete to the deck's flashcards and their
examples, so the deleted deck's cards leave Library and the study session
with it.

The affordance is a danger `Text`-variant `HButton` at the bottom of the
form plus an `HAlertDialog` confirmation — the same shape the card editor
uses for "Delete card".

### Effects

`NewDeckUiEffect`: `NavigateBack`, `DeckDeleted`, `ShowMessage(messageRes)`.

### Layout

A close/action top bar (`HIconButton` close, `metadata` label, the
Create/Save action as plain text enabled by `isValid && !isLoading`), a
`displayMedium` headline, then the form:
`HInput` for name and description and `HTagInput` for tags (Enter or comma
commits a tag, with label and supporting text). The form is `DeckForm`, built
entirely from `core/ui` components; its private `NameField` takes the focus
when the screen opens in create mode, and `DescriptionField` closes the
keyboard on Done.

## Persistence

- Read/write: 100% local on `HelloDb` via repos and use cases from
  `:domain` / `:data`.
- Soft delete preserves data and respects `LOCAL_FIRST.md`.
