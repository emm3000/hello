package com.emm.hello.di

import com.emm.domain.authoring.RetryEnrichmentUseCase
import com.emm.domain.flashcard.UpdateFlashcardUseCase
import com.emm.hello.newfeatures.card.EditFlashcardViewModel
import com.emm.hello.newfeatures.card.FlashcardDetailViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val cardModule: Module = module {
    factoryOf(::UpdateFlashcardUseCase)
    factoryOf(::RetryEnrichmentUseCase)
    viewModel {
        FlashcardDetailViewModel(
            flashcardId = it.get(),
            flashcardRepository = get(),
            generationCredits = get(),
            retryEnrichment = get(),
            clock = get(),
            undoEventHolder = get(),
        )
    }
    viewModel { EditFlashcardViewModel(it.get(), get(), get(), get()) }
}
