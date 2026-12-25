package com.emm.domain.suggestion

interface SavedWordsRepository {
    suspend fun fetchRecentWords(limit: Int): List<String>

    suspend fun fetchAllWords(): List<String>
}
