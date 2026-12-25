package com.emm.hello.di.shared

import com.emm.hello.BuildConfig
import com.emm.hello.analytics.FirebaseProductAnalytics
import com.emm.hello.analytics.LogcatProductAnalytics
import com.emm.hello.analytics.ProductAnalytics
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val analyticsModule: Module = module {
    single<ProductAnalytics> {
        if (BuildConfig.DEBUG) {
            LogcatProductAnalytics()
        } else {
            FirebaseProductAnalytics(FirebaseAnalytics.getInstance(androidContext()))
        }
    }
}
