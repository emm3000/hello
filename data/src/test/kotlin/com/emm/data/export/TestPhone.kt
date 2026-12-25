package com.emm.data.export

import android.content.ContentResolver
import android.net.Uri
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.JdbcCursor
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.deck.DefaultDeckRepository
import com.emm.data.deck.DefaultTagRepository
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.data.flashcard.DefaultFlashcardReviewRepository
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.FsrsCard
import com.emm.domain.flashcard.FsrsState
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.study.ReviewGrade
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayOutputStream
import java.util.Properties
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json

class TestPhone(private val driver: SqlDriver = inMemoryDriverWithForeignKeys()) {

    val db = HelloDb(driver)
    val decks = DefaultDeckRepository(db, DefaultTagRepository(db))
    val flashcards = DefaultFlashcardRepository(db = db, json = Json, ioDispatcher = Dispatchers.IO)
    private val reviews = DefaultFlashcardReviewRepository(db)

    suspend fun createDeck(id: String) {
        decks.create(
            CreateDeckInput(
                name = "Deck $id",
                description = "",
                tags = listOf("tag of $id"),
                id = id.toDeckId(),
            ),
        )
    }

    suspend fun createReviewedCard(id: String, deckId: String) {
        createCard(id = id, deckId = deckId)
        review(id)
    }

    suspend fun createCard(id: String, deckId: String) {
        flashcards.create(
            CreateFlashcardInput(
                id = id.toFlashcardId(),
                deckId = deckId.toDeckId(),
                word = "word of $id",
                meaning = "meaning of $id",
                translation = "",
                phonetic = "",
            ),
        )
        flashcards.upsertExamples(
            examples = listOf(Example(exampleId = "", text = "An example of $id.", translation = "", type = "")),
            flashcardId = id.toFlashcardId(),
        )
    }

    suspend fun review(cardId: String) {
        reviews.update(
            card = FsrsCard(
                flashcardId = cardId.toFlashcardId(),
                state = FsrsState.REVIEW,
                stability = 12.5,
                difficulty = 4.2,
                lastReviewedAt = 1_000L,
                nextReviewAt = 2_000L,
                interval = 1L,
                reps = 1L,
                lapses = 0L,
            ),
            grade = ReviewGrade.GOOD,
        )
    }

    suspend fun exportBackup(): String {
        val file = ByteArrayOutputStream()
        val contentResolver: ContentResolver = mockk()
        every { contentResolver.openOutputStream(any()) } returns file

        ExportBackupDataSource(db, contentResolver).export(mockk<Uri>()).getOrThrow()
        return file.toString()
    }

    suspend fun restore(backup: String): Result<Unit> {
        val contentResolver: ContentResolver = mockk()
        every { contentResolver.openInputStream(any()) } returns backup.byteInputStream()

        return ImportBackupDataSource(db, contentResolver).import(mockk<Uri>())
    }

    fun insertRow(table: String, values: Map<String, Any?>) {
        val columns: String = values.keys.joinToString()
        val literals: String = values.values.joinToString { value -> if (value is String) "'$value'" else "$value" }
        driver.execute(identifier = null, sql = "INSERT INTO $table ($columns) VALUES ($literals)", parameters = 0)
    }

    fun column(table: String, name: String): List<String?> = readRows("SELECT $name FROM $table ORDER BY 1")
        .map { row -> row.single() }

    fun everyRow(): Map<String, List<List<String?>>> = BACKUP_TABLES.associateWith { table ->
        readRows("SELECT * FROM $table ORDER BY 1, 2")
    }

    fun readRows(sql: String): List<List<String?>> = driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor -> QueryResult.Value(cursor.readEveryRow()) },
        parameters = 0,
    ).value

    private fun SqlCursor.readEveryRow(): List<List<String?>> {
        val columnCount: Int = (this as JdbcCursor).resultSet.metaData.columnCount
        return buildList {
            while (next().value) add(List(columnCount) { index -> getString(index) })
        }
    }

    companion object {
        val BACKUP_TABLES: List<String> = listOf(
            "Deck",
            "Flashcard",
            "FlashcardExample",
            "Tag",
            "DeckTag",
            "ReviewEvent",
            "ReviewProjection",
        )
    }
}

fun inMemoryDriverWithForeignKeys(): JdbcSqliteDriver {
    val foreignKeysOn: Properties = Properties().apply { put("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn)
    HelloDb.Schema.create(driver)
    return driver
}
