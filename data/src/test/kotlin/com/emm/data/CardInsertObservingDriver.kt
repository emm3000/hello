package com.emm.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.util.Properties

class CardInsertObservingDriver(private val driver: SqlDriver) : SqlDriver by driver {

    var onCardInserted: (cardCount: Int) -> Unit = {}
    private var cardCount: Int = 0

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        val result: QueryResult<Long> = driver.execute(identifier, sql, parameters, binders)
        if ("INTO Flashcard (" in sql) {
            cardCount += 1
            onCardInserted(cardCount)
        }
        return result
    }

    fun rejectInsert(table: String, condition: String) {
        val trigger: String = "CREATE TRIGGER reject_insert BEFORE INSERT ON $table WHEN $condition " +
            "BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        driver.execute(identifier = null, sql = trigger, parameters = 0)
    }

    fun acceptEveryInsert() {
        driver.execute(identifier = null, sql = "DROP TRIGGER reject_insert", parameters = 0)
    }

    companion object {
        fun inMemory(): CardInsertObservingDriver {
            val foreignKeysOn: Properties = Properties().apply { put("foreign_keys", "true") }
            val driver = CardInsertObservingDriver(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn))
            HelloDb.Schema.create(driver)
            return driver
        }
    }
}
