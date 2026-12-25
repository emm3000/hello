# Found in wave 1: wave plan

Goal: fix the two defects the readable screens wave found and left alone, and the missing undo on the Capture path found while ticketing them. Tickets: `.scratch/found-in-wave-1/issues/`.

| Wave | Tickets | Why together or apart |
| --- | --- | --- |
| 1 | 19, 20 | Different feature packages (`capture`, `card`), no shared file or `core/ui` component. Only 20 touches a DI module (`di/NewModule.kt`) |
| 2 | 21 | Alone, blocked by 19 and 20. It changes `NewRoot.kt`, `di/NewModule.kt` (shared with 20), `library` and `deck`, moves the `LibraryViewModelTest` cases 20 adds, and must fit the Capture layout 19 leaves |
| 3 | 22, 23 | 22 changes only `capture`, 23 changes `data` and `suggest`. Both follow 21 |
| 4 | 26 | Found by 22. Changes only `capture`, so it follows 25 of `parallel-features` |
| 4 | 27 | Found in the review of 23. Changes only `data`; can run beside 26 |
| 5 | 38 | Found in the review of 27. Changes `domain/authoring`, `domain/flashcard` and `data/flashcard`: not beside 31 or 34 of `readable-core`. Waits for the owner's answer |

Base: `main` at `f1e779cf` or later, which includes the ticket 18 split of the library screen. Ticket 20 changes only `LibraryViewModelTest` in that package.

Undo has one owner at the app root (21) for cards and decks. A collector per landing screen was rejected; the reason is in the ticket.
