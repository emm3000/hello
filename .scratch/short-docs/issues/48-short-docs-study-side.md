# 48: Docs: shorten Suggest, Settings, Study and Today

Status: ready-for-agent
Device: none
Blocked by: 47
**Branch:** docs/48-short-docs-study-side

Apply the rule of ticket 47 in `docs/README.md` to `SUGGEST_CURRENT.md`, `SETTINGS_CURRENT.md`, `STUDY_CURRENT.md` and `TODAY_CURRENT.md`, 865 lines together. `CAPTURE_CURRENT.md` is the example to follow. Row 3: a judgment per line.

## Acceptance
- [ ] One commit per doc. The target is 40 to 80 lines each; a rule is never dropped to reach it.
- [ ] The comments have, per doc, the same table as ticket 47: every rule, failure case and limit of the old doc and where it is now.
- [ ] A decision with a rejected alternative becomes an ADR with the next free number; the second branch to land renumbers its own.
- [ ] A statement the code contradicts is not carried over; the comments list it.
- [ ] No link to a heading that no longer exists; `scripts/check` green
