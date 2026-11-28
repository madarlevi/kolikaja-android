// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.BuildConfig
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.InstanceMeta
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.openExternalLink
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Source of this app (AGPL-3.0); the server's own source comes from GET /meta. */
private const val APP_SOURCE_URL = "https://github.com/madarlevi/kolikaja-android"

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { SettingsViewModel(it) }
    val meta by vm.meta.collectAsStateWithLifecycle()
    val app by vm.appState.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val allowHttp = appContainer().allowHttp
    val open: (String) -> Unit = { openExternalLink(uri, it, allowHttp) }
    val muted = LocalKoliKajaColors.current.textMuted
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.settings_account), style = MaterialTheme.typography.titleMedium)
            app.session?.let {
                Text(it.displayName)
                Text(it.email, color = muted)
            }
            Text(stringResource(R.string.settings_server), style = MaterialTheme.typography.titleMedium)
            Text(listOfNotNull(meta?.name, app.serverUrl).joinToString(" · "), color = muted)
            Button(onClick = vm::changeDormitory, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_change_dormitory))
            }
            OutlinedButton(onClick = { vm.logout(forgetServer = false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_logout))
            }
            TextButton(onClick = { vm.logout(forgetServer = true) }) { Text(stringResource(R.string.auth_change_server)) }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
            Text(stringResource(R.string.about_copyright))
            Text(stringResource(R.string.about_license), color = muted)
            TextButton(onClick = { open(APP_SOURCE_URL) }) { Text(stringResource(R.string.about_source_app)) }
            meta?.let { m ->
                val source = m.sourceCodeUrl.toString()
                TextButton(onClick = { open(source) }) { Text(stringResource(R.string.about_source_server, m.serverVersion)) }
                m.legal.privacyPolicyUrl?.let { url ->
                    TextButton(onClick = { open(url.toString()) }) { Text(stringResource(R.string.about_privacy)) }
                }
                m.legal.termsUrl?.let { url ->
                    TextButton(onClick = { open(url.toString()) }) { Text(stringResource(R.string.about_terms)) }
                }
                m.legal.operatorContact?.let { Text(stringResource(R.string.about_operator, it), color = muted) }
            }
            Text(stringResource(R.string.about_trademark), color = muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
