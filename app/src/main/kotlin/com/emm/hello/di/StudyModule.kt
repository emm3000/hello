package com.emm.hello.di

import com.emm.data.flashcard.DefaultFlashcardReviewRepository
import com.emm.domain.flashcard.FlashcardReviewRepository
import com.emm.domain.flashcard.FsrsParameters
import com.emm.domain.study.GetStudySessionUseCase
import com.emm.domain.study.ScheduleFlashcardReviewUseCase
import com.emm.hello.newfeatures.study.StudyViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val studyModule: Module = module {
    single { FsrsParameters.DEFAULT }
    factoryOf(::DefaultFlashcardReviewRepository) bind FlashcardReviewRepository::class
    factory { GetStudySessionUseCase(get(), get(), get(), get()) }
    factoryOf(::ScheduleFlashcardReviewUseCase)
    viewModel {
        StudyViewModel(
            deckId = it.get(),
            extraNewCards = it.get(),
            getStudySessionUseCase = get(),
            scheduleFlashcardReviewUseCase = get(),
            flashcardReviewRepository = get(),
            productAnalytics = get(),
        )
    }
}
