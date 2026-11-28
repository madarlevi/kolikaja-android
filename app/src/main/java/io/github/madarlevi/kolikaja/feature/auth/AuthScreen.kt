// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.auth

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.InstanceMeta
import io.github.madarlevi.kolikaja.api.models.NativeLoginRequest
import io.github.madarlevi.kolikaja.api.models.RegisterRequest
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.auth.Session
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.errorText
import io.github.madarlevi.kolikaja.core.ui.fieldReasonRes
import io.github.madarlevi.kolikaja.core.ui.openExternalLink
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import io.github.madarlevi.kolikaja.feature.about.LegalLinks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val register: Boolean = false,
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val busy: Boolean = false,
    val error: ApiError? = null
) {
    override fun toString(): String = "AuthUiState(register=$register, busy=$busy)"
}

/** Login and registration against [serverUrl]; one instance per server (keyed by the caller). */
class AuthViewModel(private val container: AppContainer, private val serverUrl: String) : ViewModel() {
    private val mutableState = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = mutableState.asStateFlow()

    /** The server's public information, for its privacy and terms links before registering. */
    private val mutableMeta = MutableStateFlow<InstanceMeta?>(null)
    val meta: StateFlow<InstanceMeta?> = mutableMeta.asStateFlow()

    init {
        viewModelScope.launch {
            val result = apiCall { container.apiFactory.meta(serverUrl).getInstanceMeta() }
            if (result is ApiResult.Ok) mutableMeta.value = result.value
        }
    }

    fun setRegister(register: Boolean) = mutableState.update { it.copy(register = register, error = null) }

    fun onEmail(v: String) = mutableState.update { it.copy(email = v, error = null) }

    fun onPassword(v: String) = mutableState.update { it.copy(password = v, error = null) }

    fun onDisplayName(v: String) = mutableState.update { it.copy(displayName = v, error = null) }

    fun submit() {
        val s = state.value
        // Credentials only ever go to the server that is saved right now.
        if (container.sessionManager.state.value.serverUrl != serverUrl) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val api = container.apiFactory.plainAuth(serverUrl)
            if (s.register) {
                val registered = apiCall {
                    api.register(RegisterRequest(email = s.email.trim(), password = s.password, displayName = s.displayName.trim()))
                }
                if (registered is ApiResult.Err) {
                    mutableState.update { it.copy(busy = false, error = registered.error) }
                    return@launch
                }
            }
            val label = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(DEVICE_LABEL_MAX)
            when (val result = apiCall { api.loginNative(NativeLoginRequest(s.email.trim(), s.password, label.ifBlank { null })) }) {
                is ApiResult.Ok -> {
                    val session = Session(
                        accessToken = result.value.accessToken,
                        refreshToken = result.value.refreshToken,
                        userId = result.value.user.id.toString(),
                        displayName = result.value.user.displayName,
                        email = result.value.user.email
                    )
                    // Stored only if the saved server is still the one the login went to.
                    container.sessionManager.startSession(session, serverUrl)
                    mutableState.value = AuthUiState()
                }
                is ApiResult.Err -> mutableState.update { it.copy(busy = false, error = result.error) }
            }
        }
    }

    private companion object {
        const val DEVICE_LABEL_MAX = 100
    }
}

@Composable
fun AuthScreen(serverUrl: String, onAbout: () -> Unit) {
    val vm = appViewModel(key = "auth-$serverUrl") { AuthViewModel(it, serverUrl) }
    val state by vm.state.collectAsStateWithLifecycle()
    val meta by vm.meta.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val container = appContainer()
    val passwordHint: (@Composable () -> Unit)? = if (state.register) {
        { Text(stringResource(R.string.auth_password_hint)) }
    } else {
        null
    }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        PrimaryTabRow(selectedTabIndex = if (state.register) 1 else 0) {
            Tab(selected = !state.register, onClick = { vm.setRegister(false) }, text = { Text(stringResource(R.string.auth_login_tab)) })
            Tab(selected = state.register, onClick = { vm.setRegister(true) }, text = { Text(stringResource(R.string.auth_register_tab)) })
        }
        OutlinedTextField(
            value = state.email,
            onValueChange = vm::onEmail,
            label = { Text(stringResource(R.string.auth_email)) },
            singleLine = true,
            isError = state.error?.reasonFor("email") != null,
            supportingText = fieldError(state.error, "email"),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.register) {
            OutlinedTextField(
                value = state.displayName,
                onValueChange = vm::onDisplayName,
                label = { Text(stringResource(R.string.auth_display_name)) },
                singleLine = true,
                isError = state.error?.reasonFor("display_name") != null,
                supportingText = fieldError(state.error, "display_name"),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = state.password,
            onValueChange = vm::onPassword,
            label = { Text(stringResource(R.string.auth_password)) },
            singleLine = true,
            isError = state.error?.reasonFor("password") != null,
            supportingText = fieldError(state.error, "password") ?: passwordHint,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        state.error?.let { Text(errorText(it), color = MaterialTheme.colorScheme.error) }
        // The operator's privacy policy and terms are offered before an account is created.
        val m = meta
        if (state.register && m != null) {
            LegalLinks(m) { openExternalLink(uri, it, container.allowHttp) }
        }
        Button(onClick = vm::submit, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            when {
                state.busy -> CircularProgressIndicator(Modifier.padding(2.dp))
                state.register -> Text(stringResource(R.string.auth_register_button))
                else -> Text(stringResource(R.string.auth_login_button))
            }
        }
        Text(stringResource(R.string.auth_server_line, serverUrl), color = LocalKoliKajaColors.current.textMuted)
        TextButton(onClick = { scope.launch { container.sessionManager.forgetServer() } }) {
            Text(stringResource(R.string.auth_change_server))
        }
        TextButton(onClick = onAbout) { Text(stringResource(R.string.about_title)) }
    }
}

private fun fieldError(error: ApiError?, field: String): (@Composable () -> Unit)? {
    val res = fieldReasonRes(error?.reasonFor(field)) ?: return null
    return { Text(stringResource(res)) }
}
