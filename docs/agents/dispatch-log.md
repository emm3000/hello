# Dispatch log

Outcomes of every reviewed branch, used to tune `.claude/skills/wave/SKILL.md` §Decision Gates from evidence instead of opinion. `scripts/land` adds one row to Recent per branch. When Recent passes 20 rows, the oldest fold into Summary.

Cause, for a first-review FIX FIRST: `checklist` (a rule the peer had and missed), `judgment` (no rule covered it and the call was wrong), `spec` (the ticket was thin or wrong).

## Summary

One line per row and model:effort pair; a row that changes model gets a new line.

| Row | Model:effort | Branches | First-review MERGE | FIX FIRST: checklist | FIX FIRST: judgment | FIX FIRST: spec |
| --- | --- | --- | --- | --- | --- | --- |

## Recent

| Date | Branch | Ticket | Row | Model:effort | First review | Cause |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-12-24 | refactor/16-split-capture-screen | 16 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/17-split-card-screens | 17 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/18-split-library-and-today | 18 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | fix/20-undo-delete-from-edit | 20 | 4 | opus:high | MERGE |  |
| 2026-12-24 | fix/19-capture-save-above-keyboard | 19 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | fix/21-one-undo-owner-at-the-root | 21 | 4 | opus:high | MERGE |  |
| 2026-12-24 | fix/22-capture-error-focus-leftovers | 22 | 2 | opus:medium | FIX FIRST | checklist |
| 2026-12-24 | fix/23-restored-card-of-a-deleted-deck | 23 | 4 | opus:high | FIX FIRST | checklist |
| 2026-12-24 | chore/25-reject-cross-feature-imports | 25 | 3 | opus:high | MERGE |  |
| 2026-12-24 | refactor/24-split-koin-module-by-feature | 24 | 3 | opus:high | FIX FIRST | judgment |
| 2026-12-24 | refactor/32-readable-learning-notes | 32 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | fix/27-enrichment-of-a-deleted-card | 27 | 4 | opus:high | MERGE |  |
| 2026-12-24 | fix/26-capture-landscape-keyboard | 26 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/08-remove-flashcard-with-review | 08 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/37-drop-unreachable-note-checks | 37 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/28-split-text-input | 28 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/31-one-review-mapping | 31 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/33-one-answer-for-the-capture-deck | 33 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/29-shorten-shared-controls | 29 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | fix/41-empty-library-headline-cut | 41 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/34-smaller-flashcard-repository | 34 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/30-split-new-deck-screen | 30 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | fix/42-dialog-icon-almost-invisible | 42 | 3 | opus:medium | MERGE |  |
| 2026-12-24 | fix/39-letter-lost-while-typing | 39 | 2 | opus:medium | MERGE |  |
| 2026-12-24 | refactor/35-readable-deck-and-review-writes | 35 | 4 | opus:high | MERGE |  |
| 2026-12-24 | chore/40-shared-screen-comparison | 40 | 3 | opus:medium | FIX FIRST | judgment |
| 2026-12-24 | refactor/36-give-each-catch-all-a-reason | 36 | 3 | opus:medium | FIX FIRST | judgment |
| 2026-12-24 | fix/38-enrichment-overwrites-a-hand-edit | 38 | 4 | opus:high | MERGE |  |
| 2026-12-24 | fix/43-half-installed-store-deck | 43 | 4 | opus:high | MERGE |  |
| 2026-12-24 | fix/45-edit-writes-only-what-changed | 45 | 4 | opus:high | FIX FIRST | spec |
| 2026-12-24 | docs/47-doc-rule-and-capture | 47 | 3 | opus:medium | FIX FIRST | judgment |
| 2026-12-24 | fix/46-half-seeded-starter-deck | 46 | 4 | opus:high | FIX FIRST | judgment |
| 2026-12-24 | docs/48-short-docs-study-side | 48 | 3 | opus:medium | FIX FIRST | judgment |
| 2026-12-24 | docs/49-short-docs-cards-side | 49 | 3 | opus:medium | FIX FIRST | judgment |
| 2026-12-24 | fix/50-backup-with-a-deleted-card | 50 | 4 | opus:high | FIX FIRST | checklist |
| 2026-12-24 | fix/52-long-saved-text-stops-suggest | 52 | 2 | opus:medium | FIX FIRST | checklist |
| 2026-12-24 | fix/51-second-tap-on-a-grade | 51 | 2 | opus:medium | FIX FIRST | checklist |
