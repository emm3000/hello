package com.emm.hello.di

import com.emm.hello.newfeatures.onboarding.OnboardingViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val onboardingModule: Module = module {
    viewModel { OnboardingViewModel(get(), get(), get()) }
}
