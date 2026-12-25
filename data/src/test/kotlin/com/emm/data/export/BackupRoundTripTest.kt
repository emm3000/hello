package com.emm.data.export

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRoundTripTest {

    @Test
    fun `every column of the seven tables comes back`() = runTest {
        val oldPhone = TestPhone()
        TestPhone.BACKUP_TABLES.forEach { table -> oldPhone.insertRow(table, oldPhone.valueForEveryColumn(table)) }
        val newPhone = TestPhone()

        newPhone.restore(oldPhone.exportBackup()).getOrThrow()

        assertEquals(oldPhone.everyRow(), newPhone.everyRow())
    }

    private fun TestPhone.valueForEveryColumn(table: String): Map<String, Any?> =
        readRows("SELECT name, type, cid FROM pragma_table_info('$table')").associate { (name, type, position) ->
            val column: String = checkNotNull(name)
            column to when {
                column == "deletedAt" -> null
                column in LINKED_VALUES -> LINKED_VALUES.getValue(column)
                column == "id" -> "id-of-$table"
                type == "TEXT" -> "value of $column"
                else -> checkNotNull(position).toInt() + 1
            }
        }

    private companion object {
        val LINKED_VALUES: Map<String, String> = mapOf(
            "deckId" to "id-of-Deck",
            "flashcardId" to "id-of-Flashcard",
            "tagId" to "id-of-Tag",
            "eventId" to "id-of-ReviewEvent",
            "sourceEventId" to "id-of-ReviewEvent",
            "enrichmentStatus" to "FAILED",
        )
    }
}
