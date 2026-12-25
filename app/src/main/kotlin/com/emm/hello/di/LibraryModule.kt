package com.emm.hello.di

import com.emm.domain.library.SearchLibraryUseCase
import com.emm.hello.newfeatures.library.LibraryViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val libraryModule: Module = module {
    factoryOf(::SearchLibraryUseCase)
    viewModel { params ->
        LibraryViewModel(
            searchLibrary = get(),
            getDecksUseCase = get(),
            clock = get(),
            initialDeckId = params.getOrNull(),
        )
    }
}
