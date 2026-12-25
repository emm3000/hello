# 46: Startup: the starter deck can stay incomplete

Status: ready-for-agent
Device: emulator
Blocked by: 43, 45
**Branch:** fix/46-half-seeded-starter-deck

`DefaultSeedDataInitializer.seedStarterDeck` saves the deck "First words", then each of its 8 cards, then each example on its own, and sets the flag last. If a card fails, startup passes its 5 seconds or the app is killed, the next start finds a deck, sets the flag and never adds the missing cards. It is the first thing a new user sees, and the Store does not offer that deck. Found by reading in ticket 43 and confirmed by its review, not run.
Row 4: several tables in one write, `startup/`. No schema change. Read `docs/ONBOARDING_CURRENT.md` §Starter deck seeding, `LOCAL_FIRST.md` and the comments of ticket 43.
Decision: the same as ticket 43. The deck and its cards are saved in one transaction with the inserts that ticket already shares; the flag and the default deck are set after it.

## Acceptance
- [ ] Reproduced first by a test on a real database: a failure on a later card, and a cancellation in the middle, leave a short deck that the next start accepts as complete.
- [ ] After the fix both leave nothing, and the next start seeds all 8 cards with their examples.
- [ ] A stop between the transaction and the flag gives one deck, complete, with a default deck chosen, and no second copy.
- [ ] A user with decks and no flag is still not seeded, and a user who deletes the starter deck does not get it back.
- [ ] The stored rows are the same as before the change, in the same Library order.
- [ ] In `InstallCuratedDeckTest`, the deck left halfway starts with cards in it and the test asserts that they do not change.
- [ ] A first launch on an emulator with a clean install of the app shows 8 cards. Use an AVD where that needs no wipe, or say that it was not run.
- [ ] `ONBOARDING_CURRENT.md` describes the seed as it is now; `scripts/check` green
