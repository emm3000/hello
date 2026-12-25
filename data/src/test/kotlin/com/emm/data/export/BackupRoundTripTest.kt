package com.emm.data.export

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import java.io.File
import java.util.Properties
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupRoundTripTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a backup made after deleting a card holds nothing of that card`() = runTest {
        val phone = TestPhone()
        phone.createDeck("live-deck")
        phone.createReviewedCard("live-card", deckId = "live-deck")
        phone.createReviewedCard("deleted-card", deckId = "live-deck")
        phone.flashcards.softDeleteFlashcard("deleted-card".toFlashcardId())

        val backup: BackupEnvelope = Json.decodeFromString(phone.exportBackup())

        assertEquals(listOf("live-card"), backup.flashcards.map { it.id })
        assertEquals(listOf("live-card"), backup.examples.map { it.flashcardId })
        assertEquals(listOf("live-card"), backup.reviewEvents.map { it.flashcardId })
        assertEquals(listOf("live-card"), backup.reviewProjections.map { it.flashcardId })
    }

    @Test
    fun `a backup made after deleting a deck holds nothing of the deck or its cards`() = runTest {
        val phone = TestPhone()
        phone.createDeck("live-deck")
        phone.createReviewedCard("live-card", deckId = "live-deck")
        phone.createDeck("deleted-deck")
        phone.createReviewedCard("card-of-deleted-deck", deckId = "deleted-deck")
        phone.decks.softDeleteDeck("deleted-deck".toDeckId())

        val backup: BackupEnvelope = Json.decodeFromString(phone.exportBackup())

        assertEquals(listOf("live-deck"), backup.decks.map { it.id })
        assertEquals(listOf("live-deck"), backup.deckTags.map { it.deckId })
        assertEquals(listOf("live-card"), backup.examples.map { it.flashcardId })
        assertEquals(listOf("live-card"), backup.reviewEvents.map { it.flashcardId })
        assertEquals(listOf("live-card"), backup.reviewProjections.map { it.flashcardId })
    }

    @Test
    fun `a live card in a deleted deck comes back as it was, and so does the deck`() = runTest {
        val oldPhone = TestPhone()
        oldPhone.createDeck("deleted-deck")
        oldPhone.createReviewedCard("undone-card", deckId = "deleted-deck")
        oldPhone.db.deckQueries.softDelete(now = 1_700_000_000_000L, id = "deleted-deck")
        val newPhone = TestPhone()

        newPhone.restore(oldPhone.exportBackup()).getOrThrow()

        TABLES_OF_A_CARD.forEach { table ->
            val rows: String = "SELECT * FROM $table"
            assertEquals(oldPhone.readRows(rows), newPhone.readRows(rows))
        }
    }

    @Test
    fun `every column of the seven tables comes back`() = runTest {
        val oldPhone = TestPhone()
        TestPhone.BACKUP_TABLES.forEach { table -> oldPhone.insertRow(table, oldPhone.valueForEveryColumn(table)) }
        val newPhone = TestPhone()

        newPhone.restore(oldPhone.exportBackup()).getOrThrow()

        assertEquals(oldPhone.everyRow(), newPhone.everyRow())
    }

    @Test
    fun `more than a thousand rows of every kind are exported once each`() = runTest {
        val oldPhone = TestPhone()
        oldPhone.db.transaction {
            repeat(ROWS_ACROSS_TWO_PAGES) { index -> oldPhone.insertOneRowOfEveryTable(index) }
        }
        val newPhone = TestPhone()

        newPhone.restore(oldPhone.exportBackup()).getOrThrow()

        val everyRow: Map<String, List<List<String?>>> = newPhone.everyRow()
        everyRow.forEach { (table, rows) -> assertEquals(table, ROWS_ACROSS_TWO_PAGES, rows.size) }
        assertEquals(oldPhone.everyRow(), everyRow)
    }

    @Test
    fun `a review saved while the backup is being made does not break the backup`() = runTest {
        val databaseUrl: String = "jdbc:sqlite:${File(folder.root, "phone.db").path}"
        val driver = QueryObservingDriver(JdbcSqliteDriver(databaseUrl, sharedDatabaseProperties()))
        HelloDb.Schema.create(driver)
        val phone = TestPhone(driver)
        phone.createDeck("deck")
        phone.createReviewedCard("card", deckId = "deck")
        val sameData = TestPhone(JdbcSqliteDriver(databaseUrl, sharedDatabaseProperties()))
        driver.beforeQueryOf("ReviewProjection") { runBlocking { sameData.review("card") } }

        val backup: String = phone.exportBackup()

        assertEquals(2, phone.column("ReviewEvent", "eventId").size)
        TestPhone().restore(backup).getOrThrow()
    }

    private fun sharedDatabaseProperties(): Properties = Properties().apply {
        put("foreign_keys", "true")
        put("journal_mode", "WAL")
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

    private fun TestPhone.insertOneRowOfEveryTable(index: Int) {
        TestPhone.BACKUP_TABLES.forEach { table ->
            val row: Map<String, Any?> = valueForEveryColumn(table).mapValues { (column, value) ->
                val isIdentity: Boolean = column == "id" || column == "name" || column.endsWith("Id")
                if (isIdentity) "$value-$index" else value
            }
            insertRow(table, row)
        }
    }

    private class QueryObservingDriver(private val driver: SqlDriver) : SqlDriver by driver {

        private var observedTable: String? = null
        private var onQuery: () -> Unit = {}

        fun beforeQueryOf(table: String, action: () -> Unit) {
            observedTable = table
            onQuery = action
        }

        override fun <R> executeQuery(
            identifier: Int?,
            sql: String,
            mapper: (SqlCursor) -> QueryResult<R>,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<R> {
            val table: String? = observedTable
            if (table != null && "FROM $table" in sql) {
                observedTable = null
                onQuery()
            }
            return driver.executeQuery(identifier, sql, mapper, parameters, binders)
        }
    }

    private companion object {
        const val ROWS_ACROSS_TWO_PAGES: Int = 1_005
        val TABLES_OF_A_CARD: List<String> =
            listOf("Deck", "Flashcard", "FlashcardExample", "ReviewEvent", "ReviewProjection")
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
