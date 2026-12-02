// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.DormitoryRole

/** Where the admin panel can go. */
data class AdminNavigation(val onSettings: () -> Unit, val onReports: () -> Unit, val onSanctions: () -> Unit, val onMembers: () -> Unit)

/** Entry of the admin panel; dormitory settings are for administrators only (the server requires it). */
@Composable
fun AdminHomeScreen(role: DormitoryRole?, navigation: AdminNavigation, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    AdminScaffold(stringResource(R.string.admin_title), onBack, snackbar) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (role == DormitoryRole.ADMIN) AdminButton(R.string.admin_settings, navigation.onSettings)
            AdminButton(R.string.admin_reports, navigation.onReports)
            AdminButton(R.string.admin_sanctions, navigation.onSanctions)
            AdminButton(R.string.admin_members, navigation.onMembers)
        }
    }
}

@Composable
private fun AdminButton(@StringRes label: Int, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}
