# Library search runs in the domain, not in SQL

`SearchLibraryUseCase` loads the cards and filters them in Kotlin, after removing accents and case from both sides. SQLite's `LIKE` ignores case only for ASCII, so `cafe` would not find `café`.

## Considered options

- **`LIKE` over a normalized column.** Rejected: it needs a schema migration and a second copy of the text to keep in step.
