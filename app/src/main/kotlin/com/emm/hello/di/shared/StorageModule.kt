package com.emm.hello.di.shared

import android.content.Context
import android.content.SharedPreferences
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.data.HelloDb
import com.emm.data.dailywords.DataStoreDailyWordsSettingsRepository
import com.emm.data.deck.DefaultDeckRepository
import com.emm.data.deck.DefaultDeckSelectionPreferencesRepository
import com.emm.data.deck.DefaultTagRepository
import com.emm.data.flashcard.DefaultFlashcardDuplicateRepository
import com.emm.data.flashcard.DefaultFlashcardEnrichmentRepository
import com.emm.data.flashcard.DefaultFlashcardRepository
import com.emm.data.flashcard.DefaultStudySessionRepository
import com.emm.data.generation.DefaultGenerationCreditsRepository
import com.emm.data.library.DefaultLibraryRepository
import com.emm.data.onboarding.DataStoreOnboardingStateRepository
import com.emm.data.reminder.DataStoreStudyReminderSettingsRepository
import com.emm.data.remote.DataStore
import com.emm.data.remote.provideSharedPreferences
import com.emm.data.study.DataStoreDailyNewCardLimitRepository
import com.emm.data.study.DefaultStudyStatsRepository
import com.emm.data.suggestion.DefaultSavedWordsRepository
import com.emm.data.suggestion.DefaultSuggestionHistoryRepository
import com.emm.data.suggestion.DefaultWordSuggestionCache
import com.emm.domain.dailywords.DailyWordsSettingsRepository
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.DefaultDeckSelectionRepository
import com.emm.domain.deck.GetDecksUseCase
import com.emm.domain.flashcard.FlashcardDuplicateRepository
import com.emm.domain.flashcard.FlashcardEnrichmentRepository
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.generation.GenerationCreditsRepository
import com.emm.domain.library.LibraryRepository
import com.emm.domain.onboarding.OnboardingStateRepository
import com.emm.domain.reminder.StudyReminderSettingsRepository
import com.emm.domain.study.DailyNewCardLimitRepository
import com.emm.domain.study.StudySessionRepository
import com.emm.domain.study.StudyStatsRepository
import com.emm.domain.suggestion.SavedWordsRepository
import com.emm.domain.suggestion.SuggestionHistoryRepository
import com.emm.domain.suggestion.WordSuggestionCache
import com.emm.hello.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val storageModule: Module = module {
    single { provideSqlDriver(androidContext()) }
    single<HelloDb> { provideDb(get()) }
    single<SharedPreferences> { provideSharedPreferences(androidContext()) }
    singleOf(::DataStore)
    single {
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }
    }

    factory<com.emm.domain.deck.DeckRepository> {
        DefaultDeckRepository(get(), get())
    } bind DeckRepository::class
    factoryOf(::DefaultTagRepository) bind com.emm.domain.deck.TagRepository::class
    factoryOf(::GetDecksUseCase)
    single<FlashcardRepository> {
        DefaultFlashcardRepository(db = get(), json = get(), ioDispatcher = Dispatchers.IO)
    }
    factoryOf(::DefaultFlashcardDuplicateRepository) bind FlashcardDuplicateRepository::class
    single<FlashcardEnrichmentRepository> {
        DefaultFlashcardEnrichmentRepository(db = get(), json = get(), ioDispatcher = Dispatchers.IO)
    }
    single<StudySessionRepository> {
        DefaultStudySessionRepository(db = get(), json = get(), ioDispatcher = Dispatchers.IO)
    }
    single<LibraryRepository> {
        DefaultLibraryRepository(db = get(), ioDispatcher = Dispatchers.IO)
    }
    factoryOf(::DefaultStudyStatsRepository) bind StudyStatsRepository::class
    single<SavedWordsRepository> {
        DefaultSavedWordsRepository(db = get(), ioDispatcher = Dispatchers.IO)
    }
    single<WordSuggestionCache> {
        DefaultWordSuggestionCache(db = get(), clock = get(), ioDispatcher = Dispatchers.IO)
    }
    single<SuggestionHistoryRepository> {
        DefaultSuggestionHistoryRepository(db = get(), ioDispatcher = Dispatchers.IO)
    }

    factoryOf(::DefaultDeckSelectionPreferencesRepository) bind DefaultDeckSelectionRepository::class
    single<GenerationCreditsRepository> { DefaultGenerationCreditsRepository(dataStore = get()) }
    factoryOf(::DataStoreOnboardingStateRepository) bind OnboardingStateRepository::class
    factoryOf(::DataStoreStudyReminderSettingsRepository) bind StudyReminderSettingsRepository::class
    factoryOf(::DataStoreDailyWordsSettingsRepository) bind DailyWordsSettingsRepository::class
    factoryOf(::DataStoreDailyNewCardLimitRepository) bind DailyNewCardLimitRepository::class
}

fun provideSqlDriver(context: Context): SqlDriver {
    return AndroidSqliteDriver(
        schema = HelloDb.Schema,
        context = context,
        name = "${BuildConfig.APPLICATION_ID}.db",
        callback = csm()
    )
}

fun csm() = object : AndroidSqliteDriver.Callback(schema = HelloDb.Schema) {
    override fun onOpen(db: SupportSQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }
}

fun provideDb(sqlDriver: SqlDriver): HelloDb = HelloDb(sqlDriver)
