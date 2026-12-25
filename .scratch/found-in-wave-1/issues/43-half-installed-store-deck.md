# 43: Store: a deck can stay installed halfway

Status: done
Device: emulator
Blocked by: 36, 38
**Branch:** fix/43-half-installed-store-deck

`InstallCuratedDeckUseCase` saves the deck and then each note on its own. `GetCuratedDecksUseCase` calls a deck installed as soon as its row exists. If a note fails, the Store says "Try again" but shows "Installed" and only Open, so the missing cards can never be added. Leaving the Store during an install should do the same without a message, because `StoreViewModel` runs it in `viewModelScope`. Found by reading in the review of ticket 36, not run.
Row 4: several tables in one write. No schema change expected; if one is needed, stop and report. Read `docs/STORE_CURRENT.md` §Install and `LOCAL_FIRST.md`.
Decision: an install is all or nothing. The notes are validated first, then the deck and all its cards are saved in one transaction. Counting cards to detect a half deck is rejected: the user may delete cards from an installed deck.

## Acceptance
- [x] Reproduced first by a test on a real database: a failure on a later note leaves a deck with some of its cards today. On the emulator, the comments say what leaving the Store during an install does today.
- [x] After the fix, a failure or a cancellation in the middle leaves no deck and no card, and Install is offered again.
- [x] Installing a deck that is already complete adds nothing. A deck left halfway by an older version is completed or stays as it is; the comments say which and why.
- [x] An installed deck has the same rows as before the change: ids, notes, examples, tags and enrichment status.
- [x] `STORE_CURRENT.md` describes the install as it is now; `scripts/check` green

## Comments

**Reproduced on the unfixed code (`7ff41132`).**
- Test, with the real use cases on an in-memory SQLite database: a third card that cannot be saved leaves `[yet, already]` in a deck the Store calls installed.
- `hello-1`: tapped Install on "Primeras llamadas" and then Back at once. Decks listed it with "1 card" of 25. No message. The Store showed "Installed" and only "Open deck".

**Cause.** The deck, each card and each card's examples were separate transactions. Leaving the Store cancels `viewModelScope` between two of them.

**Fix.** `InstallCuratedDeckUseCase` validates every note first. `DefaultCuratedDeckRepository.saveUnlessInstalled` then saves the deck, its tags, its cards and their examples in one transaction. A blocking transaction does not notice a cancellation, so it checks before each card and rolls back. No schema change.

**A deck left halfway by an older version stays as it is.** Nothing stored tells it apart from a deck whose cards the user deleted, and completing it would bring those cards back. The way out is to delete it in Decks and install it again; seen on `hello-1`, 1 card before and 25 after.

**The rows are the same.** All six decks were installed with the old code and with the new one, and the stored decks, tags, cards and examples were compared: 150 cards, identical except for random ids and timestamps. Timestamps are now one millisecond apart, because Library orders by them: a single stamp would have lost the catalog order.

**Seen on `hello-1` with the fix**
- Install and Back at once on "Reunión daily": 25 of 25 cards. The install is now short enough to end before the screen closes.
- "Primeras llamadas", deleted and installed again: 25 cards, 25 examples, 3 tags, all `ENRICHED`.

**Red runs, before the fix**, in `InstallCuratedDeckTest`
- `a card that cannot be saved leaves nothing and Install is offered again`: `expected:<[]> but was:<[yet, already]>`
- `an example that cannot be saved leaves nothing and Install is offered again`: `expected:<[]> but was:<[still, yet, already]>`
- `leaving in the middle of an install leaves nothing and Install is offered again`: `expected:<[]> but was:<[yet, already]>`
- `a card the user deleted does not come back when its deck is installed again`: `expected:<24> but was:<25>`
- `a deck left halfway by an older version stays as it is`: `expected:<[]> but was:<[I'm working on the login bug, ...]>`
- In `InstallCuratedDeckUseCaseTest`, `an invalid later note fails and saves nothing`, then named `a validation failure that is not a duplicate propagates`: `Expected value to be true.`

Passed from the start, so no red run: the tag that cannot be saved, the second try after a failure, the deck and card contents, the Library order, installing a complete deck again, and installing a deleted deck again.

**Tests removed.** `installing twice adds nothing` and `installing completes a partially installed deck` left the use case test: the first rule is now tested on the database, the second is no longer the rule. `CreateFlashcardUseCase`, its exact-duplicate check and the `existsExactDuplicate` query had the install as their only caller, so they left with their tests in a second commit. The tests of each curated deck already refuse a repeated note.

**The starter seed has the same gap; not changed here.** `DefaultSeedDataInitializer.seedStarterDeck` creates "First words" and then each card and its example on its own. If a card fails, the app is killed or startup passes its 5 seconds, the flag stays unset but the deck exists. The next start sees a deck, sets the flag and never adds the missing cards. Found by reading, not run. The only other code that writes a deck with its cards is the backup import, and it already uses one transaction.

**Not run.** The rollback on leaving was not seen on the device, because the install ends first; the test covers it by cancelling after the second card.

**Remaining limit.** Installing a deleted deck again replaces its row, so the old cards and their study history are gone, as before this change.

**Left on `hello-1`:** the decks "Primeras llamadas" and "Reunión daily", 25 cards each. Nothing was wiped.

**Evidence**, in `/Users/emm/AndroidStudioProjects/Hello-install/.evidence/`, five frames each (`.f1.png` to `.f5.png`). There is no `uiautomator` tree: another reader of the screen held the service.
- `43-before-decks-one-card-7ff41132`, `43-before-store-installed-7ff41132`: the defect.
- `43-after-decks-left-at-once-73529bbd`: left at once, 25 cards, above the old half deck.
- `43-after-store-reinstalled-73529bbd`: the deck installed again.
- `43-after-store-1f59dfce`, `43-after-decks-1f59dfce`: the final build.

**Checks.** `scripts/check` green in the hook of every commit; `:data:verifySqlDelightMigration` and the install on `hello-1` succeeded.

**Reading order**
1. `docs/STORE_CURRENT.md` §Install: the rule in words.
2. `domain/src/main/kotlin/com/emm/domain/curated/InstallCuratedDeckUseCase.kt`: validates every note, then saves once.
3. `domain/src/main/kotlin/com/emm/domain/curated/CuratedDeckRepository.kt`: the contract.
4. `data/src/main/kotlin/com/emm/data/curated/DefaultCuratedDeckRepository.kt`: the transaction.
5. `data/src/main/kotlin/com/emm/data/deck/DeckWrites.kt` and `data/src/main/kotlin/com/emm/data/flashcard/FlashcardInsert.kt`: the inserts shared with the two repositories, moved out of them unchanged.
6. `data/src/test/kotlin/com/emm/data/curated/InstallCuratedDeckTest.kt`: each failure, leaving halfway and installing again.
7. `domain/src/test/kotlin/com/emm/domain/curated/InstallCuratedDeckUseCaseTest.kt`: nothing is saved when a note is invalid.
8. `app/src/main/kotlin/com/emm/hello/di/StoreModule.kt`: the wiring. The rest is the removal.
