// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.server

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.InstanceMeta
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.ServerUrlCheck
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.checkServerUrl
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the `GET /meta` answer means for the app. */
enum class MetaCheck { READY, NEEDS_SETUP, NOT_KOLIKAJA }

/** Classifies a meta answer: the first administrator is created in a browser, never in the app. */
fun classifyMeta(apiV1: Boolean, setupRequired: Boolean): MetaCheck = when {
    !apiV1 -> MetaCheck.NOT_KOLIKAJA
    setupRequired -> MetaCheck.NEEDS_SETUP
    else -> MetaCheck.READY
}

data class ServerUiState(
    val url: String = "",
    val busy: Boolean = false,
    val errorRes: Int? = null,
    /** Base URL of a server that still needs its first administrator; null otherwise. */
    val setupUrl: String? = null
)

class ServerViewModel(private val container: AppContainer) : ViewModel() {
    private val mutableState = MutableStateFlow(ServerUiState(url = if (container.allowHttp) "http://10.0.2.2:8080" else "https://"))
    val state: StateFlow<ServerUiState> = mutableState.asStateFlow()

    fun onUrlChange(value: String) = mutableState.update { it.copy(url = value, errorRes = null, setupUrl = null) }

    fun connect() {
        val check = checkServerUrl(state.value.url, container.allowHttp)
        val url = when (check) {
            is ServerUrlCheck.Valid -> check.url
            ServerUrlCheck.Invalid -> return mutableState.update { it.copy(errorRes = R.string.server_error_invalid_url) }
            ServerUrlCheck.HttpsRequired -> return mutableState.update { it.copy(errorRes = R.string.server_error_https_required) }
        }
        mutableState.update { it.copy(busy = true, errorRes = null, setupUrl = null) }
        viewModelScope.launch {
            when (val result = apiCall { container.apiFactory.meta(url).getInstanceMeta() }) {
                is ApiResult.Ok -> when (classifyMeta(result.value.apiVersion == InstanceMeta.ApiVersion.V1, result.value.setupRequired)) {
                    MetaCheck.READY -> {
                        container.sessionManager.setServer(url)
                        mutableState.update { it.copy(busy = false) }
                    }
                    MetaCheck.NEEDS_SETUP -> mutableState.update { it.copy(busy = false, setupUrl = url) }
                    MetaCheck.NOT_KOLIKAJA ->
                        mutableState.update { it.copy(busy = false, errorRes = R.string.server_error_not_kolikaja) }
                }
                is ApiResult.Err -> mutableState.update { it.copy(busy = false, errorRes = result.error.messageRes()) }
            }
        }
    }
}

@Composable
fun ServerScreen(onAbout: () -> Unit) {
    val vm = appViewModel { ServerViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val allowHttp = appContainer().allowHttp
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.server_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.server_intro), color = LocalKoliKajaColors.current.textMuted)
        OutlinedTextField(
            value = state.url,
            onValueChange = vm::onUrlChange,
            label = { Text(stringResource(R.string.server_url_label)) },
            singleLine = true,
            isError = state.errorRes != null,
            supportingText = {
                val error = state.errorRes
                when {
                    error != null -> Text(stringResource(error))
                    allowHttp -> Text(stringResource(R.string.server_url_hint_debug))
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { vm.connect() }),
            modifier = Modifier.fillMaxWidth()
        )
        val setupUrl = state.setupUrl
        if (setupUrl != null) {
            Text(stringResource(R.string.server_setup_required), color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(setupUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: ActivityNotFoundException) {
                        // No browser installed: the address stays visible in the field above.
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.server_open_browser)) }
            OutlinedButton(onClick = vm::connect, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                if (state.busy) CircularProgressIndicator(Modifier.padding(2.dp)) else Text(stringResource(R.string.server_try_again))
            }
        } else {
            Button(onClick = vm::connect, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                if (state.busy) CircularProgressIndicator(Modifier.padding(2.dp)) else Text(stringResource(R.string.server_connect))
            }
        }
        TextButton(onClick = onAbout) { Text(stringResource(R.string.about_title)) }
    }
}
