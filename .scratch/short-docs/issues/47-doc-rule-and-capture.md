# 47: Docs: say only what the code cannot, starting with Capture

Status: ready-for-agent
Device: none
Blocked by: 45
**Branch:** docs/47-doc-rule-and-capture

The 14 `*_CURRENT.md` hold 2,337 lines, and much of that repeats the code: file lists, state fields, intents, effects, layout. 26 commits had to edit one of them on 2026-12-24. The owner asked for a balance on that day: shorter than today, without losing the rules or the reasons. Row 3: a judgment per line, and `.claude/`.
The rule, to be written once in `docs/README.md`:
- **Stays in a `*_CURRENT.md`**: what the screen is for in two or three lines; where to start reading, three files at most; the rules that span several files or that a reader would break by accident; the failure cases; the known limits.
- **Leaves**: what one file shows when it is opened: lists of files, fields, intents, effects, composables, strings, sizes, and the steps of one function.
- **Moves to an ADR**: a decision with a rejected alternative. An ADR says what was wanted, what was chosen, what was rejected and why, in 40 lines at most. It is not edited when the code changes; a new one replaces it.

## Acceptance
- [ ] `docs/README.md` holds the rule above in its own words, in at most 15 lines, and nothing else repeats it. `docs-keeper.md` checks the rules, failures and limits of a doc against the code, no longer its lists, and points to the rule.
- [ ] `CAPTURE_CURRENT.md` follows it. The target is about 100 lines; a rule is never dropped to reach it.
- [ ] The comments have a table of every rule, failure case and limit the old Capture doc stated, with where each one is now: the doc, an ADR, or the file and test that already say it. A reviewer can check it line by line.
- [ ] A statement the code contradicts is not carried over; the comments list it.
- [ ] `rg` finds no link to a heading that no longer exists, in `docs/`, `.claude/`, `.scratch/` tickets that are not done, `ARCHITECTURE.md` and `CLAUDE.md`.
- [ ] `scripts/check` green
