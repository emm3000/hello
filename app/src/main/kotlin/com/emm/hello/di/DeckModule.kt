package com.emm.hello.di

import com.emm.domain.deck.SoftDeleteDeckUseCase
import com.emm.domain.deck.UpdateDeckUseCase
import com.emm.hello.newfeatures.deck.DecksViewModel
import com.emm.hello.newfeatures.deck.NewDeckViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val deckModule: Module = module {
    factoryOf(::UpdateDeckUseCase)
    factoryOf(::SoftDeleteDeckUseCase)
    viewModel { DecksViewModel(get()) }
    viewModel { params ->
        NewDeckViewModel(
            deckRepository = get(),
            updateDeckUseCase = get(),
            softDeleteDeckUseCase = get(),
            undoEventHolder = get(),
            formMode = params.get(),
        )
    }
}
