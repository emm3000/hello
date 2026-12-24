# 23: Undo: a restored card whose deck is deleted

Status: ready-for-agent
Device: emulator
Blocked by: 21
**Branch:** fix/23-restored-card-of-a-deleted-deck

Delete a card, delete its deck within 10 seconds (Settings > Decks), undo the card, then let the deck offer expire: `restoreFlashcard` does not check the deck and `libraryFlashcards` filters only the card's `deletedAt`, so a live card of a deleted deck stays in Library. Found by reading in the review of ticket 21, not run.
Row 4: deletion and restore of user data. No schema change expected; if one is needed, stop and report, and read `.claude/rules/sqldelight.md` first. Read `LOCAL_FIRST.md`, `ARCHITECTURE.md` §Undo after a delete.

## Acceptance
- [ ] The sequence is reproduced first, by a `:data` test and on the emulator; the comments say what was seen.
- [ ] No sequence of card and deck deletes and undos leaves a live card in a deleted deck, visible in Library or due in Study. The comments name the rule chosen and why.
- [ ] Undoing the deck afterwards brings back the deck and the cards that were alive when it was deleted, and only those.
- [ ] Tests cover both orders of undo, both offers expiring, and a failed restore.
- [ ] The retry and "Not now" buttons of the error, offline and empty states in `SuggestScreen.kt` report their area to the undo offer, as the loaded dock does.
- [ ] `ARCHITECTURE.md` describes the rule; `scripts/check` green
