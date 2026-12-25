# 50: Backup: a file made after deleting a card cannot be restored

Status: ready-for-agent
Device: emulator
Blocked by: None
**Branch:** fix/50-backup-with-a-deleted-card

Found in ticket 48. `Export.sq` leaves out deleted cards (`allFlashcardsPaged`) but writes every example (`allExamplesPaged`), also those of the deleted cards. On import the example points to a card that is not in the file, and the app has foreign keys on (`csm` in `StorageModule.kt`), so the whole restore fails. The restore is one transaction, so the data already on the phone survives, but the file is no use on a new phone. The tests of today pass because their database has foreign keys off.
Users already hold files like this, so correcting only the export is not enough. Reviews of deleted cards are written too, and come back as rows without a card.
The backup also drops columns of the cards it keeps. `FlashcardDto` has no `capturedInput`, so "You typed: …" is gone after a restore, and no `enrichmentFailureCode`, so a card the AI refused comes back as a technical failure that offers "Try again". Found by reading in ticket 49.
Row 4: a backup that does not restore is lost data.

## Acceptance
- [ ] A file made by the old export, with the examples and reviews of deleted cards, restores: every live deck, card, example, tag and review is back, and the rows without a card are left out
- [ ] A new file holds no example, review event or review projection of a deleted card
- [ ] A card alive in a deleted deck, and a deck deleted with its cards, are covered by a test in both directions
- [ ] A restored card has the same `capturedInput` and `enrichmentFailureCode`; a file without them still restores
- [ ] The columns of the seven exported tables are compared with the DTOs one by one; the comments list each one the backup leaves out and why, or it is added
- [ ] The new file still opens in v1.11.2, which ignores unknown keys, or the comments say why it cannot
- [ ] A restore that fails for another reason still leaves the old data as it was
- [ ] The export and import tests run on a database with foreign keys on, and at least one of them failed before the fix; the comments quote it
- [ ] More than 1000 rows of one kind are exported once each; the paged queries have no `ORDER BY`, so say in the comments whether that is safe
- [ ] The export row in Settings names the file type the app really writes, in both locales
- [ ] On `hello-1`: delete a card with examples, export, import the file; Library shows the same live cards before and after
- [ ] `docs/SETTINGS_CURRENT.md` no longer lists this as a limit; `scripts/check` green
