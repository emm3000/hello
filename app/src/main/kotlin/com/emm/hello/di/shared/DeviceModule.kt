package com.emm.hello.di.shared

import com.emm.data.connectivity.AndroidConnectivityRepository
import com.emm.domain.connectivity.ConnectivityRepository
import com.emm.domain.time.Clock
import com.emm.domain.time.SystemClock
import com.emm.hello.core.audio.TextToSpeechManager
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val deviceModule: Module = module {
    single<Clock> { SystemClock }
    single<ConnectivityRepository> { AndroidConnectivityRepository(androidContext()) }
    single { TextToSpeechManager(androidContext()) }
}
