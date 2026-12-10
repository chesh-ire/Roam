package com.example.roam.di

import com.example.roam.core.database.DatabaseDriverFactory
import com.example.roam.feature.home.HomeViewModel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.koin.core.context.stopKoin
import org.koin.test.verify.verifyAll

class KoinGraphTest {
    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun `all definitions have resolvable dependencies`() {
        appModules.verifyAll()
    }

    @Test
    fun `app graph resolves at runtime`() {
        val koin = initKoin().koin
        assertNotNull(koin.get<DatabaseDriverFactory>())
        assertNotNull(koin.get<HomeViewModel>())
    }
}
