package com.emm.hello.di

import com.emm.data.curated.BundledCuratedDeckCatalog
import com.emm.data.curated.DefaultCuratedDeckRepository
import com.emm.domain.authoring.CreateFlashcardUseCase
import com.emm.domain.authoring.EnsureUniqueFlashcardInDeckUseCase
import com.emm.domain.authoring.IsExactDuplicateGeneratedNoteUseCase
import com.emm.domain.curated.CuratedDeckCatalog
import com.emm.domain.curated.CuratedDeckRepository
import com.emm.domain.curated.GetCuratedDecksUseCase
import com.emm.domain.curated.InstallCuratedDeckUseCase
import com.emm.hello.newfeatures.store.StoreViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val storeModule: Module = module {
    single<CuratedDeckCatalog> { BundledCuratedDeckCatalog() }
    single<CuratedDeckRepository> {
        DefaultCuratedDeckRepository(db = get(), json = get(), ioDispatcher = Dispatchers.IO)
    }
    factoryOf(::GetCuratedDecksUseCase)
    factoryOf(::InstallCuratedDeckUseCase)
    factoryOf(::CreateFlashcardUseCase)
    factoryOf(::EnsureUniqueFlashcardInDeckUseCase)
    factoryOf(::IsExactDuplicateGeneratedNoteUseCase)
    viewModel { StoreViewModel(get(), get(), get()) }
}
