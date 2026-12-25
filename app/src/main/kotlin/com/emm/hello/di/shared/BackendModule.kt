package com.emm.hello.di.shared

import com.emm.data.flashcard.RemoteFlashcardGenerationRepository
import com.emm.data.remote.AppCheckTokenProvider
import com.emm.data.remote.FunctionsTransport
import com.emm.data.remote.SessionInitializer
import com.emm.data.remote.SupabaseFunctionsTransport
import com.emm.data.remote.SupabaseSessionInitializer
import com.emm.data.suggestion.CannedWordSuggestionRepository
import com.emm.data.suggestion.RemoteWordSuggestionRepository
import com.emm.domain.flashcard.FlashcardGenerationRepository
import com.emm.domain.suggestion.WordSuggestionRepository
import com.emm.domain.telemetry.GenerationTelemetry
import com.emm.hello.BuildConfig
import com.emm.hello.remote.FirebaseAppCheckTokenProvider
import com.emm.hello.telemetry.CrashlyticsGenerationTelemetry
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import org.koin.core.module.Module
import org.koin.dsl.module

val backendModule: Module = module {
    single {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        ) {
            install(Auth) {
                enableLifecycleCallbacks = false
            }
            install(Functions)
        }
    }
    single<Auth> { get<SupabaseClient>().auth }
    single<FunctionsTransport> { SupabaseFunctionsTransport(get<SupabaseClient>().functions) }
    single<SessionInitializer> { SupabaseSessionInitializer(get()) }
    single<AppCheckTokenProvider> { FirebaseAppCheckTokenProvider() }
    single<GenerationTelemetry> { CrashlyticsGenerationTelemetry() }
    single<FlashcardGenerationRepository> {
        RemoteFlashcardGenerationRepository(
            transport = get(),
            session = get(),
            appCheck = get(),
            telemetry = get(),
            credits = get(),
            json = get(),
        )
    }
    single<WordSuggestionRepository> {
        if (BuildConfig.USE_CANNED_AI) {
            CannedWordSuggestionRepository()
        } else {
            RemoteWordSuggestionRepository(
                transport = get(),
                session = get(),
                appCheck = get(),
                telemetry = get(),
                credits = get(),
                json = get(),
            )
        }
    }
}
