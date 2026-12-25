package com.emm.hello.di

import android.content.Context
import com.emm.hello.newfeatures.deck.DeckFormMode
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import java.time.ZoneId
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify

class KoinModulesTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `every definition in the app modules resolves`() {
        module { includes(appModules) }.verify(
            extraTypes = listOf(
                Context::class,
                HttpClientEngine::class,
                HttpClientConfig::class,
                Function1::class,
                DoubleArray::class,
                DeckFormMode::class,
                ZoneId::class,
            ),
        )
    }

    @Test
    fun `no two app modules declare the same definition`() {
        koinApplication {
            allowOverride(false)
            modules(appModules)
        }
    }
}
