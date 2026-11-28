// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja

import android.app.Application
import io.github.madarlevi.kolikaja.core.AppContainer

/** Application entry point; owns the dependency container. No analytics or crash reporting. */
class KoliKajaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
