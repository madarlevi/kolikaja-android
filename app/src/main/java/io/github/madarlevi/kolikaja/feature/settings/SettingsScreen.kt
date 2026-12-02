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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onAbout: () -> Unit, onMealPreferences: () -> Unit, onAdmin: (() -> Unit)?) {
    val vm = appViewModel { SettingsViewModel(it) }
    val meta by vm.meta.collectAsStateWithLifecycle()
    val app by vm.appState.collectAsStateWithLifecycle()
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
            OutlinedButton(onClick = onMealPreferences, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_meal_preferences))
            }
            if (onAdmin != null) {
                OutlinedButton(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_admin_panel))
                }
            }
            Button(onClick = vm::changeDormitory, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_change_dormitory))
            }
            OutlinedButton(onClick = { vm.logout(forgetServer = false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_logout))
            }
            TextButton(onClick = { vm.logout(forgetServer = true) }) { Text(stringResource(R.string.auth_change_server)) }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            TextButton(onClick = onAbout) { Text(stringResource(R.string.about_title)) }
        }
    }
}
