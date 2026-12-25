# 43: Store: a deck can stay installed halfway

Status: ready-for-agent
Device: emulator
Blocked by: 36, 38
**Branch:** fix/43-half-installed-store-deck

`InstallCuratedDeckUseCase` saves the deck and then each note on its own. `GetCuratedDecksUseCase` calls a deck installed as soon as its row exists. If a note fails, the Store says "Try again" but shows "Installed" and only Open, so the missing cards can never be added. Leaving the Store during an install should do the same without a message, because `StoreViewModel` runs it in `viewModelScope`. Found by reading in the review of ticket 36, not run.
Row 4: several tables in one write. No schema change expected; if one is needed, stop and report. Read `docs/STORE_CURRENT.md` §Install and `LOCAL_FIRST.md`.
Decision: an install is all or nothing. The notes are validated first, then the deck and all its cards are saved in one transaction. Counting cards to detect a half deck is rejected: the user may delete cards from an installed deck.

## Acceptance
- [ ] Reproduced first by a test on a real database: a failure on a later note leaves a deck with some of its cards today. On the emulator, the comments say what leaving the Store during an install does today.
- [ ] After the fix, a failure or a cancellation in the middle leaves no deck and no card, and Install is offered again.
- [ ] Installing a deck that is already complete adds nothing. A deck left halfway by an older version is completed or stays as it is; the comments say which and why.
- [ ] An installed deck has the same rows as before the change: ids, notes, examples, tags and enrichment status.
- [ ] `STORE_CURRENT.md` describes the install as it is now; `scripts/check` green
