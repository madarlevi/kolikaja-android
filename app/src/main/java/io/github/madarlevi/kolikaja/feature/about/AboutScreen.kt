// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.openExternalLink
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Source of this app (AGPL-3.0-only); the server's own source comes from GET /meta. */
private const val APP_SOURCE_URL = "https://github.com/madarlevi/kolikaja-android"

/** Loads the public instance information of [serverUrl] (no login needed). */
class AboutViewModel(container: AppContainer, serverUrl: String?) : ViewModel() {
    private val mutableMeta = MutableStateFlow<InstanceMeta?>(null)
    val meta: StateFlow<InstanceMeta?> = mutableMeta.asStateFlow()

    init {
        if (serverUrl != null) {
            viewModelScope.launch {
                val result = apiCall { container.apiFactory.meta(serverUrl).getInstanceMeta() }
                if (result is ApiResult.Ok) mutableMeta.value = result.value
            }
        }
    }
}

private enum class AboutPage { ABOUT, LICENSE, OPEN_SOURCE }

/**
 * About and licences (AGPL "Appropriate Legal Notices"): copyright, licence statement, the
 * licence text, third-party notices, source code of the app and of the server, and the
 * operator's legal links. Works without a session.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutFlow(serverUrl: String?, onClose: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(AboutPage.ABOUT) }
    BackHandler { if (page == AboutPage.ABOUT) onClose() else page = AboutPage.ABOUT }
    val title = when (page) {
        AboutPage.ABOUT -> stringResource(R.string.about_title)
        AboutPage.LICENSE -> stringResource(R.string.about_view_license)
        AboutPage.OPEN_SOURCE -> stringResource(R.string.about_open_source)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    TextButton(onClick = { if (page == AboutPage.ABOUT) onClose() else page = AboutPage.ABOUT }) {
                        Text(stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (page) {
            AboutPage.ABOUT -> AboutContent(
                serverUrl,
                onLicense = { page = AboutPage.LICENSE },
                onOpenSource = { page = AboutPage.OPEN_SOURCE },
                modifier = modifier
            )
            AboutPage.LICENSE -> AssetText(listOf("AGPL-3.0.txt"), modifier)
            AboutPage.OPEN_SOURCE -> AssetText(listOf("NOTICES.txt", "Apache-2.0.txt", "protobuf-BSD-3-Clause.txt"), modifier)
        }
    }
}

@Composable
private fun AboutContent(serverUrl: String?, onLicense: () -> Unit, onOpenSource: () -> Unit, modifier: Modifier) {
    val vm = appViewModel(key = "about-$serverUrl") { AboutViewModel(it, serverUrl) }
    val meta by vm.meta.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val allowHttp = appContainer().allowHttp
    val open: (String) -> Unit = { openExternalLink(uri, it, allowHttp) }
    val muted = LocalKoliKajaColors.current.textMuted
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.about_copyright))
        Text(stringResource(R.string.about_license), color = muted)
        TextButton(onClick = onLicense) { Text(stringResource(R.string.about_view_license)) }
        TextButton(onClick = onOpenSource) { Text(stringResource(R.string.about_open_source)) }

        TextButton(onClick = { open(APP_SOURCE_URL) }) { Text(stringResource(R.string.about_source_app)) }
        SelectionContainer { Text(APP_SOURCE_URL, color = muted, style = MaterialTheme.typography.bodySmall) }
        meta?.let { m ->
            val source = m.sourceCodeUrl.toString()
            TextButton(onClick = { open(source) }) { Text(stringResource(R.string.about_source_server, m.serverVersion)) }
            SelectionContainer { Text(source, color = muted, style = MaterialTheme.typography.bodySmall) }
            LegalLinks(m, open)
        }
        Text(stringResource(R.string.about_trademark), color = muted, style = MaterialTheme.typography.bodySmall)
    }
}

/** The operator's privacy, terms and trademark links and contact, as published by the server. */
@Composable
fun LegalLinks(meta: InstanceMeta, open: (String) -> Unit) {
    meta.legal.privacyPolicyUrl?.let { url ->
        TextButton(onClick = { open(url.toString()) }) { Text(stringResource(R.string.about_privacy)) }
    }
    meta.legal.termsUrl?.let { url ->
        TextButton(onClick = { open(url.toString()) }) { Text(stringResource(R.string.about_terms)) }
    }
    meta.legal.trademarksUrl?.let { url ->
        TextButton(onClick = { open(url.toString()) }) { Text(stringResource(R.string.about_trademarks)) }
    }
    meta.legal.operatorContact?.let {
        Text(stringResource(R.string.about_operator, it), color = LocalKoliKajaColors.current.textMuted)
    }
}

/** Shows licence files from assets/licenses verbatim. */
@Composable
private fun AssetText(names: List<String>, modifier: Modifier) {
    val context = LocalContext.current
    val text = remember(names) {
        names.joinToString("\n\n----------------------------------------\n\n") { name ->
            context.assets.open("licenses/$name").bufferedReader().use { it.readText() }
        }
    }
    SelectionContainer(modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
    }
}
