package com.emm.hello.di.shared

import com.emm.data.localfirst.DefaultLocalIdentityInitializer
import com.emm.data.localfirst.LocalDeviceIdentityProvider
import com.emm.data.seed.DefaultSeedDataInitializer
import com.emm.domain.authoring.FindPendingEnrichmentsUseCase
import com.emm.domain.localfirst.LocalIdentityInitializer
import com.emm.domain.seed.SeedDataInitializer
import com.emm.hello.R
import com.emm.hello.core.activity.CurrentActivityHolder
import com.emm.hello.enrichment.FlashcardEnrichmentScheduler
import com.emm.hello.startup.AppStartupCoordinator
import com.emm.hello.startup.AppStartupViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val startupModule: Module = module {
    single { CurrentActivityHolder() }
    factoryOf(::LocalDeviceIdentityProvider)
    factoryOf(::DefaultLocalIdentityInitializer) bind LocalIdentityInitializer::class
    single<SeedDataInitializer> {
        DefaultSeedDataInitializer(
            db = get(),
            json = get(),
            ioDispatcher = Dispatchers.IO,
            deckRepository = get(),
            dataStore = get(),
            deckSelectionRepository = get(),
            deckName = androidContext().getString(R.string.onboarding_seed_deck_name),
        )
    }
    factoryOf(::FindPendingEnrichmentsUseCase)
    single {
        AppStartupCoordinator(
            localIdentityInitializer = get(),
            seedDataInitializer = get(),
            onboardingStateRepository = get(),
            findPendingEnrichments = get(),
            requeueEnrichments = { ids -> ids.forEach { FlashcardEnrichmentScheduler.enqueue(androidContext(), it) } },
        )
    }
    viewModel { AppStartupViewModel(get()) }
}
