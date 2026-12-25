# 46: Startup: the starter deck can stay incomplete

Status: done
Device: emulator
Blocked by: 43, 45
**Branch:** fix/46-half-seeded-starter-deck

`DefaultSeedDataInitializer.seedStarterDeck` saves the deck "First words", then each of its 8 cards, then each example on its own, and sets the flag last. If a card fails, startup passes its 5 seconds or the app is killed, the next start finds a deck, sets the flag and never adds the missing cards. It is the first thing a new user sees, and the Store does not offer that deck. Found by reading in ticket 43 and confirmed by its review, not run.
Row 4: several tables in one write, `startup/`. No schema change. Read `docs/ONBOARDING_CURRENT.md` §Starter deck seeding, `LOCAL_FIRST.md` and the comments of ticket 43.
Decision: the same as ticket 43. The deck and its cards are saved in one transaction with the inserts that ticket already shares; the flag and the default deck are set after it.

## Acceptance
- [x] Reproduced first by a test on a real database: a failure on a later card, and a cancellation in the middle, leave a short deck that the next start accepts as complete.
- [x] After the fix both leave nothing, and the next start seeds all 8 cards with their examples.
- [x] A stop between the transaction and the flag gives one deck, complete, with a default deck chosen, and no second copy.
- [x] A user with decks and no flag is still not seeded, and a user who deletes the starter deck does not get it back.
- [x] The stored rows are the same as before the change, in the same Library order.
- [x] In `InstallCuratedDeckTest`, the deck left halfway starts with cards in it and the test asserts that they do not change.
- [x] A first launch on an emulator with a clean install of the app shows 8 cards. Use an AVD where that needs no wipe, or say that it was not run.
- [x] `ONBOARDING_CURRENT.md` describes the seed as it is now; `scripts/check` green

## Comments

**Reproduced on the unfixed code (`9bcdf48b`)**, with the real repositories on an in-memory SQLite database. A third card that cannot be saved, or a start cancelled after the second card, leaves `[water, hello]`. The next start sets the flag and adds nothing.

**Cause.** The deck, each card and each example were separate transactions, and the next start only asks whether a deck exists.

**Fix.** `DefaultSeedDataInitializer` saves the deck, its 8 cards and their examples in one transaction, then sets the default deck, then the flag. No schema change.

**A stop between the transaction and the flag.** The next start finds the starter deck as the only deck, makes it the default and sets the flag. This also applies to any user with exactly one deck and no flag: that deck becomes the stored default. Capture already chose it, because it falls back to the oldest deck. A user with several decks gets no default, as before.

**What is shared with the Store install, and what is not.** The loop that saves the cards in order, with their examples, and stops on a cancellation is now `insertCardsWithExamples`, used by both. Each caller keeps its own transaction, because the check that opens it and the deck it writes are different. `CuratedCard` became `CreateFlashcardWithExamplesInput`, because the starter cards are not curated ones.

**The rows are the same.** All tables were dumped after a seed with the old code and with the new one: identical except for ids and timestamps, which were left out of the comparison. The Library order is the intended one, last card first, and is now fixed: the old code could give two cards the same millisecond, and Library then ordered those two by their random id. It happened in the red run.

**Red runs, before the fix**, in `DefaultSeedDataInitializerTest`
- `a card that cannot be saved leaves nothing`: `expected:<[]> but was:<[water, hello]>`
- `an example that cannot be saved leaves nothing`: `expected:<[]> but was:<[friend, water, hello]>`
- `a start cancelled in the middle leaves nothing`: `expected:<[]> but was:<[water, hello]>`
- `the start after a failed one seeds the whole deck`: `expected:<[thank you, to work, book, house, to eat, friend, water, hello]> but was:<[water, hello]>`
- `the start after a cancelled one seeds the whole deck`: the same assertion and values.
- `a new install gets the starter deck as its default deck`: `expected:<[thank you, to work, book, house, to eat, friend, water, hello]> but was:<[thank you, to work, house, book, friend, to eat, water, hello]>`, the tied timestamps.
- `the start after a stop between the saved deck and the flag chooses that deck and adds no copy`: `expected null, but was:<DeckId(...)>`. The old code set the default before the cards, so this run failed in the setup. With the fix in place and the step that chooses the default removed, it fails on `expected:<DeckId(...)> but was:<null>`.

Passed from the start: the texts of a card, the user with decks and no flag, and the deleted starter deck. The last two now run on the database and replace two tests on mocks. `a deck left halfway by an older version stays as it is`, in `InstallCuratedDeckTest`, now starts with two cards and also passed at once.

**First launch on `hello-1`.** The app there has data, so it was opened under a temporary guest user of the emulator, whose app storage was empty. Nothing was wiped or uninstalled. Library showed the 8 cards in order; the database had one deck, 8 cards and 8 examples; the flag and the default deck were set. Opening the app again still showed 8. The app of the main user kept its 9 words. The guest user was gone after the next boot.

**Not run on a device.** A failure or a stop in the middle of the seed; the tests cover them.

**Remaining limit.** A starter deck an older version left short stays short: nothing stored tells it apart from a deck whose cards the user deleted.

**Evidence**, in `/Users/emm/AndroidStudioProjects/Hello-seed/.evidence/`: `46-first-launch-library-928251be`, five frames (`.f1.png` to `.f5.png`) and the `uiautomator` tree (`.xml`).

**Checks.** `./gradlew detekt testDebugUnitTest :domain:test` and `scripts/check` in the hook of every commit: green.

**Reading order**
1. `docs/ONBOARDING_CURRENT.md` §Starter deck seeding: the rule in words.
2. `data/src/main/kotlin/com/emm/data/seed/DefaultSeedDataInitializer.kt`: the transaction and what comes after it.
3. `data/src/main/kotlin/com/emm/data/flashcard/FlashcardInsert.kt`: the loop shared with the Store.
4. `data/src/main/kotlin/com/emm/data/curated/DefaultCuratedDeckRepository.kt`: the Store install, now using that loop.
5. `data/src/test/kotlin/com/emm/data/seed/DefaultSeedDataInitializerTest.kt`: each way a start can stop, and the start after it.
6. `data/src/test/kotlin/com/emm/data/CardInsertObservingDriver.kt`: how the tests make an insert fail or stop halfway.
7. `data/src/test/kotlin/com/emm/data/curated/InstallCuratedDeckTest.kt`: the deck left halfway, now with cards.
8. `domain/src/main/kotlin/com/emm/domain/flashcard/CreateFlashcardInput.kt`: the renamed type. The rest is that rename and the wiring in `StartupModule.kt`.
