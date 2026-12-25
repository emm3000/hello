package com.emm.hello.di

import com.emm.domain.study.GetDashboardStatsUseCase
import com.emm.hello.newfeatures.today.TodayViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val todayModule: Module = module {
    factory { GetDashboardStatsUseCase(get(), get(), get()) }
    viewModel { TodayViewModel(get(), get()) }
}
