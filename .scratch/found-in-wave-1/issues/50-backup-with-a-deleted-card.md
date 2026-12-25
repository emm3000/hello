# 50: Backup: a file made after deleting a card cannot be restored

Status: done
Device: emulator
Blocked by: None
**Branch:** fix/50-backup-with-a-deleted-card

Found in ticket 48. `Export.sq` leaves out deleted cards (`allFlashcardsPaged`) but writes every example (`allExamplesPaged`), also those of the deleted cards. On import the example points to a card that is not in the file, and the app has foreign keys on (`csm` in `StorageModule.kt`), so the whole restore fails. The restore is one transaction, so the data already on the phone survives, but the file is no use on a new phone. The tests of today pass because their database has foreign keys off.
Users already hold files like this, so correcting only the export is not enough. Reviews of deleted cards are written too, and come back as rows without a card.
The backup also drops columns of the cards it keeps. `FlashcardDto` has no `capturedInput`, so "You typed: …" is gone after a restore, and no `enrichmentFailureCode`, so a card the AI refused comes back as a technical failure that offers "Try again". Found by reading in ticket 49.
Row 4: a backup that does not restore is lost data.

## Acceptance
- [x] A file made by the old export, with the examples and reviews of deleted cards, restores: every live deck, card, example, tag and review is back, and the rows without a card are left out
- [x] A new file holds no example, review event or review projection of a deleted card
- [x] A card alive in a deleted deck, and a deck deleted with its cards, are covered by a test in both directions
- [x] A restored card has the same `capturedInput` and `enrichmentFailureCode`; a file without them still restores
- [x] The columns of the seven exported tables are compared with the DTOs one by one; the comments list each one the backup leaves out and why, or it is added
- [x] The new file still opens in v1.11.2, which ignores unknown keys, or the comments say why it cannot
- [x] A restore that fails for another reason still leaves the old data as it was
- [x] The export and import tests run on a database with foreign keys on, and at least one of them failed before the fix; the comments quote it
- [x] More than 1000 rows of one kind are exported once each; the paged queries have no `ORDER BY`, so say in the comments whether that is safe
- [x] The export row in Settings names the file type the app really writes, in both locales
- [x] On `hello-1`: delete a card with examples, export, import the file; Library shows the same live cards before and after
- [x] `docs/SETTINGS_CURRENT.md` no longer lists this as a limit; `scripts/check` green

## Comments

Cause: the export left out the deleted rows but kept the rows that point to them, and the foreign keys refused those. Found in two forms, both reproduced on the old code:

1. The examples and reviews of a deleted card, or of the cards of a deleted deck.
2. A live card in a deleted deck. Up to v1.11.2, undoing a card after deleting its deck left one, seen in Library and due in Study (fixed in `348de31c`). The file held the card without its deck.

No schema change: the table definitions, the migrations and the snapshots are as they were.

### Decisions to check

- **A live card in a deleted deck is kept, not dropped**, because the user saw it in Library and studied it. A new file takes its deck along, still deleted. An old file never had that deck, so the restore adds it with no name and as deleted. No screen shows the name of that deck.
- **The reviews of deleted cards are lost with a restore**, as the ticket asks. They counted for the streak and for the new cards of the day, so both can go down after a restore. It is now a limit in `SETTINGS_CURRENT.md`.
- A file whose examples or reviews lost their card for another reason restores too, without those rows: nothing in the file tells the two cases apart.

### Tests and their red run

All of them run with foreign keys on. The three older classes (`ExportBackupDataSourceTest`, `ImportBackupDataSourceTest`, `ExportImportIntegrationTest`) now do too; some of their data had reviews without a card or an event, and got them.
The two files in `data/src/test/resources/backup` were written by the old export, whose code is the same in v1.11.2.

| Test | Failure on the old code |
|---|---|
| `an old backup with the examples and reviews of deleted cards restores every live row` | `[SQLITE_CONSTRAINT_FOREIGNKEY] A foreign key constraint failed` |
| `a live card whose deleted deck is not in an old backup comes back` | `[SQLITE_CONSTRAINT_FOREIGNKEY] A foreign key constraint failed` |
| `a backup made after deleting a card holds nothing of that card` | `expected:<[live-card]> but was:<[live-card, deleted-card]>` |
| `a backup made after deleting a deck holds nothing of the deck or its cards` | `expected:<[live-card]> but was:<[live-card, card-of-deleted-deck]>` |
| `a live card in a deleted deck comes back as it was, and so does the deck` | `[SQLITE_CONSTRAINT_FOREIGNKEY] A foreign key constraint failed` |
| `every column of the seven tables comes back` | `expected` has `value of capturedInput`, `was` has `null`; the same for the other three columns |
| `more than a thousand rows of every kind are exported once each` | the same four columns; the row counts were already right |
| `a review saved while the backup is being made does not break the backup` | `[SQLITE_CONSTRAINT_FOREIGNKEY] A foreign key constraint failed` |

Two more guard the import and passed from the start: `a backup without the event of a live card's schedule fails and keeps the old data` and `a backup without the tag of a live deck fails and keeps the old data`. Both fail after the old rows were erased, so they also hold the rollback.

### Columns against the DTOs

| Table | Columns | In the DTO | Left out |
|---|---|---|---|
| Deck | 6 | 6 | none |
| Flashcard | 32 | was 28, now 32 | none; added `capturedInput`, `enrichmentFailureCode`, `enrichmentFailureReason`, `promptVersion` |
| FlashcardExample | 8 | 8 | none |
| Tag | 4 | 4 | none |
| DeckTag | 3 | 3 | none |
| ReviewEvent | 11 | 11 | none |
| ReviewProjection | 13 | 13 | none |

`every column of the seven tables comes back` reads the columns from the database, so a column added later and forgotten in the backup fails it.

### v1.11.2 opens the new file

The version stays 2. The importer of v1.11.2 was run in a throwaway test against new files: it restores them, also the one with a live card in a deleted deck, and only drops the four new columns.

### Paging without `ORDER BY`

It was not safe. With nobody writing, the pages were right. A write between two queries could move rows from one page to another, and a review saved between the events and the projections left a schedule without its event: a file that cannot be restored. Now all the queries run in one transaction and are ordered by primary key. The file is written after the transaction, so a slow file provider does not hold the database.
A file that already has that last defect is still refused: the ticket asks that a file broken in another way fails.

### On `hello-1`

- Build `928251be`, before the fix: deleted `I'm working on the login bug` (one example) and `gap56786` (one review), exported, restored: "Couldn't restore the backup.", `FOREIGN KEY constraint failed (code 787)` in the log.
- Build `7864eb95`, same file: "Backup restored". The 64 live cards came back with their deck, status and number of examples. Six of them lost `capturedInput`, which that file never had.
- Build `7864eb95`, new file: the same two cards deleted, and a nonsense word captured so the AI refused it. Exported and restored: the 65 live cards are identical before and after, `capturedInput` and `unintelligible` included, and the refused card still offers "Write it myself", not "Try again".
- Neither run proves anything about the schedule of a live card: the only review on `hello-1` was of a deleted card. The unit tests cover it: `an old backup with the examples and reviews of deleted cards restores every live row`, `every column of the seven tables comes back` and `import of schema v2 backup preserves real FSRS fields verbatim`.
- The data `hello-1` had before the test was put back at the end.

Captures, each with frames `.f1` to `.f5` and its `.xml`, in `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/`:

- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-export-row-before-928251be.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-export-row-en-7864eb95.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-export-row-es-7864eb95.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-old-file-restored-7864eb95.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-library-after-restore-7864eb95.f1.png`
- `/Users/emm/AndroidStudioProjects/Hello-backup/.evidence/50-refused-card-after-restore-7864eb95.f1.png`

### Reading order

1. `data/src/main/kotlin/com/emm/data/export/OldBackupRepair.kt`: what is repaired in a file from an old version.
2. `data/src/main/kotlin/com/emm/data/export/ImportBackupDataSource.kt`: the restore, which calls the repair and writes whole cards.
3. `data/src/main/sqldelight/com/emm/data/Export.sq`: which rows a backup holds.
4. `data/src/main/kotlin/com/emm/data/export/ExportBackupDataSource.kt`: the export, now in one transaction.
5. `data/src/main/kotlin/com/emm/data/export/BackupEnvelope.kt`: the shape of the file, with the four new optional fields.
6. `data/src/test/kotlin/com/emm/data/export/OldBackupRestoreTest.kt`: files from old versions, and files that must still fail.
7. `data/src/test/kotlin/com/emm/data/export/BackupRoundTripTest.kt`: what a new file holds and what comes back.
8. `data/src/test/kotlin/com/emm/data/export/TestPhone.kt`: the database with foreign keys on that both tests use.
9. The three older test classes, `strings.xml` in both locales, and `docs/SETTINGS_CURRENT.md`.
