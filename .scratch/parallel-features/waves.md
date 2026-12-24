# Parallel features: wave plan

Goal: agents can work on different features at once without editing the same files, and a reader finds a feature's wiring in one place. Tickets: `.scratch/parallel-features/issues/`.

| Wave | Tickets | Why together or apart |
| --- | --- | --- |
| 1 | 24, 25 | No shared file. 24 changes `di/`, `App.kt`, the Koin tests, both baselines, `ARCHITECTURE.md` and the feature skill; 25 changes `scripts/`, `.claude/rules/architecture.md`, `capture`, `card` and `shared` |

Starts after 22 and 23 of `found-in-wave-1` land: 22 shares `capture` with 25; 23 may share the restore definitions and `ARCHITECTURE.md` with 24.

Both are row 3, opus:high.
