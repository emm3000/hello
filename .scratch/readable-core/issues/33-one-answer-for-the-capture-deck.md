# 33: Capture and Suggest: one use case says where a word is saved

Status: done
Device: emulator
Blocked by: 24, 26
**Branch:** refactor/33-one-answer-for-the-capture-deck

`CaptureViewModel` and `SuggestViewModel` take eight dependencies. Both take `GetDecksUseCase` only to pass its decks to `ResolveCaptureDeckUseCase`. Row 3: Koin modules in `di/`. Blocked by 26, which changes `capture`, and 24, which splits the modules.
Decision: `ObserveCaptureDecksUseCase` in `domain/deck/` returns `Flow<CaptureDeckChoice>` and replaces `ResolveCaptureDeckUseCase`. Capture collects it; Suggest reads its first value. `GetDecksUseCase` stays for Library and Decks.

Trap: the default deck is read on every emission, not once. Keep that, so a deck chosen in Capture is the one Suggest uses next.

## Acceptance
- [x] The cases of `ResolveCaptureDeckUseCaseTest` pass against the new use case with the same expected decks. A new case: after the default deck changes, the next emission has the new target.
- [x] `rg 'ResolveCaptureDeck' app domain docs` prints nothing.
- [x] `rg 'CaptureViewModel\$\(|SuggestViewModel\$\(' app/detekt-baseline.xml` prints nothing: two `LongParameterList` entries leave, none is added. The `TooGenericExceptionCaught` entries of both classes stay for ticket 36.
- [x] `CaptureViewModelTest` and `SuggestViewModelTest` change only in how the ViewModel is built.
- [x] Emulator, with two decks: choose the second deck in Capture and save a word; add a word from Suggest; Library shows both in that deck. If Suggest has no words, list that half as not run. `adb logcat` shows no Koin exception.
- [x] `docs/CAPTURE_CURRENT.md` and `docs/SUGGEST_CURRENT.md` name the new use case.
- [x] `scripts/check` green

## Comments

`ObserveCaptureDecksUseCase` takes `DeckRepository` directly, not `GetDecksUseCase`. `GetDecksUseCase` now has only Library and Decks as consumers, so it stays in `StorageModule.kt` and the table in `ARCHITECTURE.md` is still right. The new use case took the place of the old one in `CardCreationModule.kt`, because Capture and Suggest both use it.

Tests, in `ObserveCaptureDecksUseCaseTest`. The first run had a use case that returned every deck and no target, and all four failed:

- `curated installs are not candidates when a user deck exists`: `expected:<[starter]> but was:<[starter, curated-phrasal-verbs]>`
- `every live deck is a candidate when only curated installs exist`: `expected:<curated-spanish-traps> but was:<null>`
- `a stored default outside the candidates falls back to the oldest candidate`: `expected:<starter> but was:<null>`
- `after the default deck changes the next emission has the new target` (new): `expected:<starter> but was:<null>`

The new case then failed alone against a version that read the default deck once per call, which is the trap of this ticket: `expected:<travel> but was:<starter>`. The messages are shortened here to the deck ids.

Checks:

- `rg 'ResolveCaptureDeck' app domain docs`: prints nothing.
- `rg 'CaptureViewModel\$\(|SuggestViewModel\$\(' app/detekt-baseline.xml`: prints nothing. Two `LongParameterList` entries left, none was added, and both `TooGenericExceptionCaught` entries stay.
- `CaptureViewModelTest` and `SuggestViewModelTest`: the diff touches only the imports and `buildViewModel`.
- `scripts/check`: green.

Emulator, `hello-2`, build of `19577f6d`: with "First words" and a new deck "Travel", Travel was chosen in Capture and "borrow" was saved. The app was then stopped and Suggest was opened with the extra that the daily words notification sends, and "menu" was added. Library filtered by Travel shows 2 words, "borrow" and "Can I see the menu?", the second being the card added from "menu" after its enrichment. Travel is the newer deck, so the oldest-deck fallback cannot explain the result. `adb logcat` shows Koin starting with 130 definitions and no Koin exception.

No screen changed. The Library capture is `/Users/emm/AndroidStudioProjects/Hello-decks/.evidence/33-library-travel-19577f6d.png`.

Reading order:

1. `ObserveCaptureDecksUseCase.kt`: which decks a word can be saved to, and which one it goes to.
2. `ObserveCaptureDecksUseCaseTest.kt`: the three moved cases and the new one.
3. `CaptureViewModel.kt`: collects the choice into its state.
4. `SuggestViewModel.kt`: reads the first choice when the selected words are added.
5. `CardCreationModule.kt`, `CaptureModule.kt`, `SuggestModule.kt`: the definition, and one argument less for each ViewModel.
6. `CaptureViewModelTest.kt`, `SuggestViewModelTest.kt`: how each ViewModel is built.
7. `app/detekt-baseline.xml`: the two entries that left.
8. `docs/CAPTURE_CURRENT.md`, `docs/SUGGEST_CURRENT.md`: the new name.
