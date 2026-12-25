# 27: Undo: enrichment that finishes on a deleted card

Status: ready-for-agent
Device: none
Blocked by: 23
**Branch:** fix/27-enrichment-of-a-deleted-card

Capture a word, delete the card while its enrichment runs, let the enrichment finish, undo the delete. The card's own update is guarded by `deletedAt IS NULL`, but `populate` in `DefaultFlashcardRepository.kt` inserts live examples without checking the card, so undo can bring back the old and the new examples together, and a card that is never undone keeps live examples. Found by reading in the review of ticket 23, not run.
Row 4: deletion and restore of user data. No schema change expected; if one is needed, stop and report. Read `ARCHITECTURE.md` §Undo after a delete and `LOCAL_FIRST.md`.

## Acceptance
- [ ] A `:data` test reproduces it first; if it cannot happen, the comments show why with path:line, the ticket closes with that answer and no code changes.
- [ ] A deleted card gains no live example, whatever finishes after the delete.
- [ ] After undo the card has one set of examples and an enrichment status that matches them, and a card left pending is enriched again by the existing retry path; the comments name that path.
- [ ] Tests cover enrichment finishing with success and with failure on a deleted card, and undo before and after it finishes.
- [ ] `DefaultFlashcardRepository.kt` does not grow past its entry in `config/file-length-baseline.txt`.
- [ ] `docs/` describes the final behavior where it covers enrichment; `scripts/check` green
