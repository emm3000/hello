# 15: Backlog: deferred ideas waiting for a decision

Status: needs-triage
Device: none
Blocked by: None
**Branch:** none

Ideas kept from the retired plans. None is a promise. One that is chosen gets its own ticket.

- **Review history**: a 30-day heatmap. Check first whether `ReviewEvent` already holds enough data.
- **Card tags**: assign, filter in Library, keep in backups. It brings back the organizing work the restructure removed.
- **Cram mode**: study a whole deck without touching its schedule.
- **Study one deck**: `StudyRoute` still accepts a deck id, but no screen passes one.
- **Remove decks**: decide whether they still earn their place.
- **Reminder per deck**, instead of one for all cards.
- **Reminder count**: it includes every new card, while `Study` limits new cards per day.
- **Quota reset at the user's midnight**: today it is 00:00 UTC, 19:00 in Lima.
- **Fund OpenRouter once** to raise its free daily limit.
- **Value objects in `Flashcard`** for word, meaning and translation. Old rows must still load.
- **Schema leftovers**: old SM-2 columns, `grade` and `rating` holding the same thing, enum columns with no `CHECK`. Each one costs a table rebuild.
