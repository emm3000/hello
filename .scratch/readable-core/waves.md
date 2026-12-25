# Readable core: wave plan

Goal: pay the rest of the frozen readability debt, so the owner can read any file without AI. Nothing the user sees changes. Follows `.scratch/readable-screens/`.

| Wave | Tickets | Why together or apart |
| --- | --- | --- |
| 1 | 32, with 26 and 27 of `found-in-wave-1` | 32 changes `data/curated` and `domain/generation`, 26 `capture`, 27 `data/flashcard`: no shared file besides the baselines |
| 2 | 28, 08, 37 | 28 is the only screen or `core/ui` ticket of its wave: Capture, Edit card, New deck and `HTagInput` use `HInput`. 08 is in `.scratch/backlog/`; it removes a study query and edits the Study Koin module. 37 changes only `domain/generation` |
| 3 | 29, 31, 33 | `core/ui`; `data/flashcard`; `capture` with `suggest`. 31 needs 08, 33 needs 24 and 26. Only 33 touches `di/` |
| 4 | 30, 34, with 41 of `found-in-wave-1` | `deck`, which needs 29; `data/flashcard`, after 27 and 31, which change the same files. Only 34 touches `di/`. 41 changes strings, `library` and a control test |
| 5 | 35, with 39 and 42 of `found-in-wave-1` | 35 changes two `data` repositories, 39 looks at `capture` and `Input.kt`, 42 changes `Dialog.kt` |
| 6 | 36, with 38 of `found-in-wave-1` and 40 of the backlog | 36 adds a reason to ViewModels of seven packages, 38 changes `domain` and `data/flashcard`, 40 changes `scripts/`. No other screen ticket runs beside 36 |

24 lands before wave 1. Do not run 26 beside 28: both compare captures of Capture.

Every ticket edits a baseline file. After a rebase conflict there, keep the deletions of both sides.

## Baseline entries

| | detekt | Length | Total |
| --- | --- | --- | --- |
| Today | 42 | 5 | 47 |
| After 24 | 39 | 4 | 43 |
| 28 | -5 | -1 | 37 |
| 29 | -5 | | 32 |
| 30 | -1 | | 31 |
| 31 | -5 | -1 | 25 |
| 32 | -5 | -1 | 19 |
| 33 | -2 | | 17 |
| 34 | -1 | -1 | 15 |
| 35 | -2 | | 13 |
| 36 | -11 | | 2 |

## Left on purpose

- `FsrsMigrationTest`, `LongParameterList`: the helper lists the columns of an old schema, and a migration test is evidence that should not be edited for style.
- `LocalOnlyLocalWritesIntegrationTest.persistDataForReopenScenario`, `LongMethod`: one scenario read top to bottom, just over the limit.
- `NewRoot.kt` has no entry and 240 lines. Ticket 21 already moved the undo offer out, and each function fits on a screen.
