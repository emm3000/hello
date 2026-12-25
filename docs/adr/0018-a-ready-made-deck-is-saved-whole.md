# A ready-made deck is saved whole, and a short one is not completed

The app writes two kinds of ready-made decks: the ones of the Store, and the starter deck of a new install. The deck and all its cards are saved in one transaction, so a failure or a stop in the middle leaves nothing, and the next try starts from the beginning. A deck that is already there is never touched.

## Considered options

- **Save the deck, then each card on its own.** Used and removed. A stop in the middle left a deck with some of its cards. The app took it for a complete one, so the missing cards could never be added.
- **Count the cards to find a short deck, and complete it.** Rejected: the user may have deleted those cards, and nothing stored tells the two cases apart. Completing the deck would bring them back.

## Consequences

A deck that an old version left short stays short. A Store deck can be deleted and installed again; the starter deck cannot.
