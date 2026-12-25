# 23: Undo: a restored card whose deck is deleted

Status: done
Device: emulator
Blocked by: 21
**Branch:** fix/23-restored-card-of-a-deleted-deck

Delete a card, delete its deck within 10 seconds (Settings > Decks), undo the card, then let the deck offer expire: `restoreFlashcard` does not check the deck and `libraryFlashcards` filters only the card's `deletedAt`, so a live card of a deleted deck stays in Library. Found by reading in the review of ticket 21, not run.
Row 4: deletion and restore of user data. No schema change expected; if one is needed, stop and report, and read `.claude/rules/sqldelight.md` first. Read `LOCAL_FIRST.md`, `ARCHITECTURE.md` §Undo after a delete.

## Acceptance
- [x] The sequence is reproduced first, by a `:data` test and on the emulator; the comments say what was seen.
- [x] No sequence of card and deck deletes and undos leaves a live card in a deleted deck, visible in Library or due in Study. The comments name the rule chosen and why.
- [x] Undoing the deck afterwards brings back the deck and the cards that were alive when it was deleted, plus any card whose own delete was undone since; no other card. (Amended, see the comments.)
- [x] Tests cover both orders of undo, both offers expiring, and a failed restore.
- [x] The retry and "Not now" buttons of the error, offline and empty states in `SuggestScreen.kt` report their area to the undo offer, as the loaded dock does.
- [x] `ARCHITECTURE.md` describes the rule; `scripts/check` green

## Comments

**Defect, reproduced on the unfixed code (`5d17bd46`).** By the `:data` test, and on `emulator-5622`: delete the card "lantern", delete its deck, undo the card, let the deck's offer expire. "lantern" stayed in Library, and Today counted it as due (4 words instead of 3). In the database its `deletedAt` was `NULL` and its deck's was not.

**Decision: an undone card rejoins its deleted deck.** The undone card and its examples take the `deletedAt` of their deck. While the deck is deleted the card stays hidden; undoing the deck brings it back with the rest; if the deck's offer expires, the card goes with the deck. Chosen by the orchestrator on 2026-12-24, who also amended the third criterion.
- Why: a user who taps Undo on both gets both back, and the card is never alive in a deleted deck.
- Rejected: refusing the card's undo with "Couldn't restore the card". A user who then undoes the deck too would lose the card.
- Rejected: restoring the deck together with the card. It reverses a delete the user did not ask to reverse.
- Cost: tapping Undo on the card shows no result by itself. There is no new message; the deck's offer follows at once and is the feedback.

The rule lives in two queries of `Flashcard.sq`. No schema change and no Kotlin change in `:data`: `restoreFlashcard` already ran both queries in one transaction.

**Red runs, on the unfixed code** (`UndoCardAndDeckDeletesTest`)
- `a card undone after its deck was deleted stays out of Library and Study`: `expected:<[]> but was:<[FlashcardId(value=deleted-card)]>`
- `a failed deck undo leaves the deck, its cards and their examples deleted`: the same message, because the undone card was already alive.

**Red runs by mutation.** The other tests passed before the fix, so production code was broken on purpose and put back.
- `undoing the card and then its deck brings back both, with their examples` and `undoing the deck and then the card brings back both, with their examples`, without restoring the examples: `expected:<1> but was:<0>`
- `undoing the deck leaves out a card deleted earlier and never undone`, with the deck's undo ignoring the exact timestamp: `expected:<[other-card]> but was:<[other-card, deleted-card]>`
- `a failed card undo leaves the card and its examples as they were`, without the transaction: `expected:<0> but was:<1>`
- `a failed deck undo leaves the deck, its cards and their examples deleted`, without the transaction: `expected:<[]> but was:<[other-card, deleted-card]>`
- `with neither delete undone no card is left`, with the deck's delete skipping its cards: `expected:<[]> but was:<[other-card]>`

**Emulator, app code at `a367622c`**
- Card undone, deck's offer expired: the deck's offer was on screen in the first capture after the tap. Afterwards Library and Today showed 3 words, without "lantern". Card and deck held the same `deletedAt`.
- Card undone, then deck undone: "QA deck" was back with 2 cards, both in Library.
- Card's offer expired, then deck undone: "QA deck" was back with 1 card; "lantern" stayed deleted.
- Suggest, offline state, landscape at font scale 1.3: the offer rests above "Try again" and "Not now" and covers neither. It covers part of the text above them.

The test deck was written into a copy of the app's database. The original database was put back and its checksum matches.

**Not run.** The error and empty states of Suggest on the emulator: debug builds use canned suggestions, which never fail or come back empty. They use the same modifier on the same buttons as the offline state. The two failed restores were tested in `:data`, not provoked on the emulator.

**Not covered.** A card already left alive in a deleted deck by an earlier build stays there; this change prevents new ones and repairs none.

**Checks.** `:data:verifySqlDelightMigration` passes. `scripts/check` ran in the hook of every commit.

**Evidence**
- `/Users/emm/AndroidStudioProjects/Hello-deck/.evidence/23-before-orphan-in-library-5d17bd46.png` (the defect)
- `/Users/emm/AndroidStudioProjects/Hello-deck/.evidence/23-deck-offer-follows-card-undo-a367622c.png`
- `/Users/emm/AndroidStudioProjects/Hello-deck/.evidence/23-library-after-both-offers-a367622c.png`
- `/Users/emm/AndroidStudioProjects/Hello-deck/.evidence/23-library-after-undoing-both-a367622c.png`
- `/Users/emm/AndroidStudioProjects/Hello-deck/.evidence/23-suggest-offline-landscape-font13-a367622c.png`

**Reading order**
1. `ARCHITECTURE.md` §Undo after a delete: the rule in words.
2. `data/src/main/sqldelight/com/emm/data/Flashcard.sq`: `restoreFlashcard` and `restoreExamplesByFlashcard`, the whole fix.
3. `data/src/test/kotlin/com/emm/data/deck/UndoCardAndDeckDeletesTest.kt`: every order of undo, both offers expiring and the two failed restores.
4. `app/src/main/kotlin/com/emm/hello/newfeatures/suggest/SuggestScreen.kt`: one modifier on each button of the three states.
5. `app/src/main/kotlin/com/emm/hello/newfeatures/suggest/SuggestScreenPreview.kt`: the previews, moved unchanged because the screen's file passed the 300-line limit.
6. `docs/SUGGEST_CURRENT.md`: lists the new file.
