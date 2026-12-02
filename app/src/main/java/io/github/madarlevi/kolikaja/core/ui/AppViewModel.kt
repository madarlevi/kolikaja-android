// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.madarlevi.kolikaja.KoliKajaApplication
import io.github.madarlevi.kolikaja.core.AppContainer

/** The app's dependency container from a composable. */
@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as KoliKajaApplication).container

/** A ViewModel built from the dependency container (manual DI, docs/DECISIONS.md A-06). */
@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String? = null, crossinline create: (AppContainer) -> VM): VM {
    val container = appContainer()
    return viewModel(key = key, factory = viewModelFactory { initializer { create(container) } })
}

/** Like [appViewModel], with a [SavedStateHandle] that survives rotation and process death. */
@Composable
inline fun <reified VM : ViewModel> appSavedViewModel(key: String? = null, crossinline create: (AppContainer, SavedStateHandle) -> VM): VM {
    val container = appContainer()
    return viewModel(key = key, factory = viewModelFactory { initializer { create(container, createSavedStateHandle()) } })
}
