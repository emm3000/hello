package com.emm.hello.di

import com.emm.domain.suggestion.MarkSuggestedWordsSeenUseCase
import com.emm.domain.suggestion.SuggestedWordsRefresher
import com.emm.hello.newfeatures.suggest.SuggestViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val suggestModule: Module = module {
    factoryOf(::MarkSuggestedWordsSeenUseCase)
    single {
        SuggestedWordsRefresher(
            observeSuggestedWords = get(),
            refreshSuggestedWords = get(),
            connectivityRepository = get(),
        )
    }
    viewModel { SuggestViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}
