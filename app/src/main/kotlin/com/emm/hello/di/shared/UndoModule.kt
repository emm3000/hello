package com.emm.hello.di.shared

import com.emm.domain.deck.RestoreDeckUseCase
import com.emm.domain.flashcard.RestoreFlashcardUseCase
import com.emm.hello.newfeatures.shared.UndoEventHolder
import com.emm.hello.newfeatures.shared.UndoOfferViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val undoModule: Module = module {
    single { UndoEventHolder() }
    factoryOf(::RestoreFlashcardUseCase)
    factoryOf(::RestoreDeckUseCase)
    viewModel { UndoOfferViewModel(get(), get(), get()) }
}
