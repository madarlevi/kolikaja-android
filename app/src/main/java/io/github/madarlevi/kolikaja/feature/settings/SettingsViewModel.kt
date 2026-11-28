// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.InstanceMeta
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val mutableMeta = MutableStateFlow<InstanceMeta?>(null)
    val meta: StateFlow<InstanceMeta?> = mutableMeta.asStateFlow()
    val appState = container.sessionManager.state

    init {
        viewModelScope.launch {
            val result = apiCall { container.api().meta.getInstanceMeta() }
            if (result is ApiResult.Ok) mutableMeta.value = result.value
        }
    }

    fun changeDormitory() {
        viewModelScope.launch { container.sessionManager.selectDormitory(null) }
    }

    /**
     * Forgets the session locally at once, then revokes it on the server (best effort). Both run
     * in the application scope, so leaving the screen cannot cancel them.
     */
    fun logout(forgetServer: Boolean) {
        val state = container.sessionManager.state.value
        val server = state.serverUrl
        val token = state.session?.accessToken
        container.appScope.launch {
            if (forgetServer) container.sessionManager.forgetServer() else container.sessionManager.endSession()
            if (server != null && token != null) {
                apiCallNoContent { container.apiFactory.logoutApi(server, token).logout() }
            }
        }
    }
}
