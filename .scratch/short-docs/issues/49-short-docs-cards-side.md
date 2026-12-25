# 49: Docs: shorten the card, deck, startup and backend docs

Status: ready-for-agent
Device: none
Blocked by: 46, 47
**Branch:** docs/49-short-docs-cards-side

Apply the rule of ticket 47 in `docs/README.md` to `LIBRARY_CURRENT.md`, `CARD_DETAIL_CURRENT.md`, `EDIT_FLASHCARD_CURRENT.md`, `DECK_CURRENT.md`, `STORE_CURRENT.md`, `ONBOARDING_CURRENT.md`, `NOTIFICATIONS_CURRENT.md`, `AI_BACKEND_CURRENT.md` and `ANALYTICS_CURRENT.md`. `CAPTURE_CURRENT.md` is the example to follow. Row 3: a judgment per line.
Trap: the last three hold few lists. The event table of `ANALYTICS_CURRENT.md` backs the Play Data safety form, and the run and deploy steps of `AI_BACKEND_CURRENT.md` are not in any code: both stay.

## Acceptance
- [ ] One commit per doc. The target is 40 to 80 lines each, except the three above; a rule is never dropped to reach it.
- [ ] The comments have, per doc, the same table as ticket 47: every rule, failure case and limit of the old doc and where it is now.
- [ ] A decision with a rejected alternative becomes an ADR with the next free number; the second branch to land renumbers its own.
- [ ] A statement the code contradicts is not carried over; the comments list it.
- [ ] No link to a heading that no longer exists; `scripts/check` green
