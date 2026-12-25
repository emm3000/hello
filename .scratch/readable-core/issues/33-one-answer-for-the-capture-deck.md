# 33: Capture and Suggest: one use case says where a word is saved

Status: ready-for-agent
Device: emulator
Blocked by: 24, 26
**Branch:** refactor/33-one-answer-for-the-capture-deck

`CaptureViewModel` and `SuggestViewModel` take eight dependencies. Both take `GetDecksUseCase` only to pass its decks to `ResolveCaptureDeckUseCase`. Row 3: Koin modules in `di/`. Blocked by 26, which changes `capture`, and 24, which splits the modules.
Decision: `ObserveCaptureDecksUseCase` in `domain/deck/` returns `Flow<CaptureDeckChoice>` and replaces `ResolveCaptureDeckUseCase`. Capture collects it; Suggest reads its first value. `GetDecksUseCase` stays for Library and Decks.

Trap: the default deck is read on every emission, not once. Keep that, so a deck chosen in Capture is the one Suggest uses next.

## Acceptance
- [ ] The cases of `ResolveCaptureDeckUseCaseTest` pass against the new use case with the same expected decks. A new case: after the default deck changes, the next emission has the new target.
- [ ] `rg 'ResolveCaptureDeck' app domain docs` prints nothing.
- [ ] `rg 'CaptureViewModel\$\(|SuggestViewModel\$\(' app/detekt-baseline.xml` prints nothing: two `LongParameterList` entries leave, none is added. The `TooGenericExceptionCaught` entries of both classes stay for ticket 36.
- [ ] `CaptureViewModelTest` and `SuggestViewModelTest` change only in how the ViewModel is built.
- [ ] Emulator, with two decks: choose the second deck in Capture and save a word; add a word from Suggest; Library shows both in that deck. If Suggest has no words, list that half as not run. `adb logcat` shows no Koin exception.
- [ ] `docs/CAPTURE_CURRENT.md` and `docs/SUGGEST_CURRENT.md` name the new use case.
- [ ] `scripts/check` green
