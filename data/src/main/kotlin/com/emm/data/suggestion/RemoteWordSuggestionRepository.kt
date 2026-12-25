package com.emm.data.suggestion

import com.emm.data.remote.AppCheckTokenProvider
import com.emm.data.remote.CreditsMetaReader
import com.emm.data.remote.FunctionsReply
import com.emm.data.remote.FunctionsReplyMapper
import com.emm.data.remote.FunctionsTransport
import com.emm.data.remote.SessionInitializer
import com.emm.data.remote.SuggestWordsRequestDto
import com.emm.domain.generation.GenerationCredits
import com.emm.domain.generation.GenerationCreditsRepository
import com.emm.domain.suggestion.WordSuggestionRepository
import com.emm.domain.suggestion.WordSuggestionRequest
import com.emm.domain.suggestion.WordSuggestions
import com.emm.domain.telemetry.GenerationTelemetry
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement

class RemoteWordSuggestionRepository(
    private val transport: FunctionsTransport,
    private val session: SessionInitializer,
    private val appCheck: AppCheckTokenProvider,
    private val telemetry: GenerationTelemetry,
    private val credits: GenerationCreditsRepository,
    private val json: Json,
) : WordSuggestionRepository {

    override suspend fun suggest(request: WordSuggestionRequest): WordSuggestions {
        val reply: FunctionsReply = send(request)
        recordCredits(reply.body)
        return read(reply)
    }

    // Any failure to ask for words is recorded and thrown again, so the caller still gets it. Without this, it would leave no report.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun send(request: WordSuggestionRequest): FunctionsReply {
        return try {
            session.ensureSession()
            transport.invoke(
                function = FUNCTION_NAME,
                body = json.encodeToJsonElement(request.toDto()),
                appCheckToken = appCheck.token(),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            telemetry.recordCallFailure(kind = KIND, attempts = 1, cause = error)
            throw error
        }
    }

    // An answer that cannot become a list of words is recorded and thrown again. Without this, bad lists would go unnoticed.
    @Suppress("TooGenericExceptionCaught")
    private fun read(reply: FunctionsReply): WordSuggestions {
        return try {
            FunctionsReplyMapper.map(reply, json) { body ->
                WordSuggestionResponseParser.parse(body, json)
            }
        } catch (error: Throwable) {
            recordReadFailure(reply, error)
            throw error
        }
    }

    private suspend fun recordCredits(body: String) {
        val reading: GenerationCredits = CreditsMetaReader.readOrNull(body, json) ?: return
        credits.record(reading)
    }

    private fun recordReadFailure(reply: FunctionsReply, error: Throwable) {
        if (reply.status == HTTP_OK) {
            telemetry.recordParseFailure(
                kind = KIND,
                responseLength = reply.body.length,
                cause = error,
            )
        } else {
            telemetry.recordCallFailure(kind = KIND, attempts = 1, cause = error)
        }
    }

    private fun WordSuggestionRequest.toDto(): SuggestWordsRequestDto = SuggestWordsRequestDto(
        recentWords = recentWords,
        excludedSituations = excludedSituations,
        excludedWords = excludedWords,
    )

    private companion object {
        const val FUNCTION_NAME: String = "suggest-words"
        const val KIND: String = "word_suggestion"
        const val HTTP_OK: Int = 200
    }
}
