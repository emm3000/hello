# 54: Decks: saving a deck that could not be read erases its description and tags

Status: ready-for-agent
Device: none
Blocked by: None
**Branch:** fix/54-unread-deck-saved-empty

Found in ticket 49 by reading, not run. When reading a deck throws, `NewDeckViewModel.loadDeck` shows a message and leaves the Edit form open and empty. Typing a name and saving writes the empty description and tags over the stored ones. A deleted deck is not affected: the save is refused.
Row 2.

## Acceptance
- [ ] A deck that was not read cannot be saved from the form, and the user can try to read it again or leave
- [ ] A test with a read that throws failed before the fix; the comments quote it
- [ ] The limit leaves `docs/DECK_CURRENT.md`; `scripts/check` green
