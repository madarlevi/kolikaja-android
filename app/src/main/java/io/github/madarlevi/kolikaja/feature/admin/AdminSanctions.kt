// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.RevokeSanctionRequest
import io.github.madarlevi.kolikaja.api.models.Sanction
import io.github.madarlevi.kolikaja.api.models.SanctionKind
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

/** Longest revoke reason the contract accepts. */
private const val REVOKE_REASON_MAX = 500

private fun sanctionsFetcher(container: AppContainer, dormitoryId: UUID): Fetcher<Sanction> = { cursor ->
    when (val r = apiCall { container.api().moderation.listSanctions(dormitoryId, true, null, cursor) }) {
        is ApiResult.Ok -> ApiResult.Ok(Page(r.value.data.filter { it.kind == SanctionKind.PHOTO_UPLOAD_BLOCK }, r.value.nextCursor))
        is ApiResult.Err -> r
    }
}

/** The active photo upload blocks of a dormitory; a moderator can lift them. */
class SanctionsViewModel(private val container: AppContainer, private val dormitoryId: UUID) :
    PagedViewModel<Sanction>(sanctionsFetcher(container, dormitoryId)) {
    fun revoke(sanction: Sanction, reason: String) = act(
        { apiCall { container.api().moderation.revokeSanction(dormitoryId, sanction.id, RevokeSanctionRequest(reason.trim())) } }
    ) { list, _ -> list.filter { it.id != sanction.id } }
}

@Composable
fun AdminSanctionsScreen(dormitoryId: String, onBack: () -> Unit) {
    val vm = appViewModel(key = "sanctions-$dormitoryId") { SanctionsViewModel(it, UUID.fromString(dormitoryId)) }
    var revoking by remember { mutableStateOf<Sanction?>(null) }
    PagedScreen(
        title = stringResource(R.string.admin_sanctions),
        onBack = onBack,
        vm = vm,
        emptyText = stringResource(R.string.admin_sanctions_empty)
    ) { sanction, busy -> SanctionCard(sanction, busy) { revoking = sanction } }
    revoking?.let { sanction ->
        RevokeDialog(onDismiss = { revoking = null }, onConfirm = { reason ->
            revoking = null
            vm.revoke(sanction, reason)
        })
    }
}

@Composable
private fun SanctionCard(sanction: Sanction, busy: Boolean, onRevoke: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale) }
    val muted = LocalKoliKajaColors.current.textMuted
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                sanction.user.displayName ?: stringResource(R.string.photo_author_deleted),
                style = MaterialTheme.typography.titleSmall
            )
            Text(sanction.reason, style = MaterialTheme.typography.bodyMedium)
            val until = sanction.endsAt?.format(format) ?: stringResource(R.string.admin_sanction_permanent)
            Text(stringResource(R.string.admin_sanction_until, until), color = muted, style = MaterialTheme.typography.labelMedium)
            OutlinedButton(onClick = onRevoke, enabled = !busy) { Text(stringResource(R.string.admin_sanction_revoke)) }
        }
    }
}

@Composable
private fun RevokeDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_sanction_revoke)) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(REVOKE_REASON_MAX) },
                label = { Text(stringResource(R.string.admin_sanction_revoke_reason)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }, enabled = reason.isNotBlank()) {
                Text(stringResource(R.string.admin_sanction_revoke))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
