package com.emm.hello.di.shared

import com.emm.domain.suggestion.ObserveSuggestedWordsUseCase
import com.emm.domain.suggestion.RefreshSuggestedWordsUseCase
import com.emm.domain.suggestion.SuggestedWordFilter
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val suggestedWordsModule: Module = module {
    factoryOf(::SuggestedWordFilter)
    factoryOf(::ObserveSuggestedWordsUseCase)
    factoryOf(::RefreshSuggestedWordsUseCase)
}
