package com.emm.domain.suggestion

data class WordSuggestionRequest(
    val recentWords: List<String>,
    val excludedSituations: List<String>,
    val excludedWords: List<String>,
) {

    companion object {

        // One text or list over these limits makes the server refuse the whole request: suggestWordsRequestSchema in supabase/functions/_shared/schema.ts.
        private const val SERVER_MAX_RECENT_WORDS: Int = 50
        private const val SERVER_MAX_RECENT_WORD_LENGTH: Int = 64
        private const val SERVER_MAX_EXCLUDED_SITUATIONS: Int = 30
        private const val SERVER_MAX_EXCLUDED_SITUATION_LENGTH: Int = 200
        private const val SERVER_MAX_EXCLUDED_WORDS: Int = 120
        private const val SERVER_MAX_EXCLUDED_WORD_LENGTH: Int = 120

        fun withinServerLimits(
            recentWords: List<String>,
            excludedSituations: List<String>,
            excludedWords: List<String>,
        ): WordSuggestionRequest = WordSuggestionRequest(
            recentWords = recentWords
                .acceptedByServer(maxLength = SERVER_MAX_RECENT_WORD_LENGTH, maxCount = SERVER_MAX_RECENT_WORDS),
            excludedSituations = excludedSituations.acceptedByServer(
                maxLength = SERVER_MAX_EXCLUDED_SITUATION_LENGTH,
                maxCount = SERVER_MAX_EXCLUDED_SITUATIONS,
            ),
            excludedWords = excludedWords
                .acceptedByServer(maxLength = SERVER_MAX_EXCLUDED_WORD_LENGTH, maxCount = SERVER_MAX_EXCLUDED_WORDS),
        )

        private fun List<String>.acceptedByServer(maxLength: Int, maxCount: Int): List<String> =
            filter { text -> text.length in 1..maxLength }.take(maxCount)
    }
}
