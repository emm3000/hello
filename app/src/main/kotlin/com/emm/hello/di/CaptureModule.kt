package com.emm.hello.di

import com.emm.domain.authoring.CreateManualFlashcardUseCase
import com.emm.hello.newfeatures.capture.CaptureViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val captureModule: Module = module {
    factoryOf(::CreateManualFlashcardUseCase)
    viewModel { CaptureViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}
