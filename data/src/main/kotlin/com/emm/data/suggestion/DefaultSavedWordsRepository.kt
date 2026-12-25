package com.emm.data.suggestion

import com.emm.data.FlashcardQueries
import com.emm.data.HelloDb
import com.emm.domain.suggestion.SavedWordsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class DefaultSavedWordsRepository(
    db: HelloDb,
    private val ioDispatcher: CoroutineDispatcher,
) : SavedWordsRepository {

    private val dao: FlashcardQueries = db.flashcardQueries

    override suspend fun fetchRecentWords(limit: Int): List<String> = withContext(ioDispatcher) {
        dao.recentWords(limit.toLong()).executeAsList()
    }

    override suspend fun fetchAllWords(): List<String> = withContext(ioDispatcher) {
        dao.allWords().executeAsList()
    }
}
