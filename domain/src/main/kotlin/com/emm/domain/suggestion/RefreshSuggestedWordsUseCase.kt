package com.emm.domain.suggestion

import com.emm.domain.time.Clock
import java.time.Duration

class RefreshSuggestedWordsUseCase(
    private val savedWordsRepository: SavedWordsRepository,
    private val suggestionRepository: WordSuggestionRepository,
    private val cache: WordSuggestionCache,
    private val historyRepository: SuggestionHistoryRepository,
    private val filter: SuggestedWordFilter,
    private val clock: Clock,
) {

    suspend operator fun invoke(): WordSuggestions {
        historyRepository.deleteShownBefore(clock.now().minus(HISTORY_RETENTION))
        val history: SuggestionHistory = historyRepository.fetch()
        val suggestions: WordSuggestions = suggestionRepository.suggest(buildRequest(history))
        val stored: WordSuggestions = suggestions.copy(words = filter.usable(suggestions.words, history.words))
        cache.replace(stored)
        return stored
    }

    private suspend fun buildRequest(history: SuggestionHistory): WordSuggestionRequest =
        WordSuggestionRequest.withinServerLimits(
            recentWords = savedWordsRepository.fetchRecentWords(SuggestedWordFilter.RECENT_WORDS_LIMIT),
            excludedSituations = history.situations.distinct(),
            excludedWords = history.words.distinct(),
        )

    companion object {
        val HISTORY_RETENTION: Duration = Duration.ofDays(60)
    }
}
