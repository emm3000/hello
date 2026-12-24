# Found in wave 1: wave plan

Goal: fix the two defects the readable screens wave found and left alone. Tickets: `.scratch/found-in-wave-1/issues/`.

| Wave | Tickets | Why together or apart |
| --- | --- | --- |
| 1 | 19, 20 | Different feature packages (`capture`, `card`), no shared file or `core/ui` component. Only 20 touches a DI module (`di/NewModule.kt`) |

Base: `main` at `f1e779cf` or later, which includes the ticket 18 split of the library screen. Ticket 20 changes only `LibraryViewModelTest` in that package.

Not ticketed: a card opened from Today > Capture and then deleted, from the detail or from edit, gets no undo, because only `LibraryViewModel` collects `UndoEvent.CardDeleted`. Where that undo should appear is a product decision, and the fix would touch `newfeatures/capture/`, so it comes after 19.
