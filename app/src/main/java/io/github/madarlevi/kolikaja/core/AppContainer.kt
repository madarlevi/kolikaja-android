// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core

import android.app.Application
import coil3.ImageLoader
import io.github.madarlevi.kolikaja.BuildConfig
import io.github.madarlevi.kolikaja.core.auth.DataStoreSessionStorage
import io.github.madarlevi.kolikaja.core.auth.KeystoreTokenCipher
import io.github.madarlevi.kolikaja.core.auth.SessionManager
import io.github.madarlevi.kolikaja.core.network.ApiFactory
import io.github.madarlevi.kolikaja.core.network.ApiServices
import io.github.madarlevi.kolikaja.core.network.ApiTokenRefresher
import io.github.madarlevi.kolikaja.core.network.stockImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container (docs/DECISIONS.md A-06): a handful of singletons, created
 * once by [io.github.madarlevi.kolikaja.KoliKajaApplication].
 */
class AppContainer(application: Application) {
    val sessionManager: SessionManager = SessionManager(
        DataStoreSessionStorage(application, KeystoreTokenCipher()),
        ApiTokenRefresher { apiFactory }
    )

    val apiFactory: ApiFactory by lazy {
        ApiFactory(sessionManager, "KoliKaja-Android/${BuildConfig.VERSION_NAME}")
    }

    /** Loads internet photos straight from Unsplash, never with KoliKaja credentials. */
    val stockImageLoader: ImageLoader by lazy { stockImageLoader(application, "KoliKaja-Android/${BuildConfig.VERSION_NAME}") }

    /** Work that must finish even when the screen that started it goes away (logout). */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Services of the saved server; only valid once a server is set. */
    fun api(): ApiServices = apiFactory.services(checkNotNull(sessionManager.state.value.serverUrl))

    /** Plain http:// servers are allowed only in debug builds (network security config). */
    val allowHttp: Boolean = BuildConfig.DEBUG
}
