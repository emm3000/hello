# 55: Library and Store: two states that show the wrong thing for a moment

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/55-library-flash-and-store-progress

Found in ticket 49 by reading, not run. No data is lost.
- Library: after the filters are cleared on "No results", "You have no cards yet." can show until the search answers.
- Store: with two installs running, the first one to end clears the progress of the other.
Row 2.

## Acceptance
- [ ] Clearing the filters never shows the empty Library while there are cards
- [ ] Each deck in the Store shows its own progress until its own install ends
- [ ] A test for each that failed before the fix; the comments quote it
- [ ] The limits leave `docs/LIBRARY_CURRENT.md` and `docs/STORE_CURRENT.md`; `scripts/check` green
