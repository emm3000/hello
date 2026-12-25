package com.emm.hello.di

import com.emm.hello.di.shared.analyticsModule
import com.emm.hello.di.shared.backendModule
import com.emm.hello.di.shared.cardCreationModule
import com.emm.hello.di.shared.deviceModule
import com.emm.hello.di.shared.notificationsModule
import com.emm.hello.di.shared.startupModule
import com.emm.hello.di.shared.storageModule
import com.emm.hello.di.shared.suggestedWordsModule
import com.emm.hello.di.shared.undoModule
import org.koin.core.module.Module

private val sharedModules: List<Module> = listOf(
    analyticsModule,
    backendModule,
    cardCreationModule,
    deviceModule,
    notificationsModule,
    startupModule,
    storageModule,
    suggestedWordsModule,
    undoModule,
)

private val featureModules: List<Module> = listOf(
    captureModule,
    cardModule,
    deckModule,
    libraryModule,
    onboardingModule,
    settingsModule,
    storeModule,
    studyModule,
    suggestModule,
    todayModule,
)

val appModules: List<Module> = sharedModules + featureModules
