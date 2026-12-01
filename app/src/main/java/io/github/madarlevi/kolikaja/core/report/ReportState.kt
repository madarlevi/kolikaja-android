// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.ReportReason
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.appContainer
import kotlinx.coroutines.launch
import java.util.UUID

private const val SCRIM_ALPHA = 0.55f

/** The report sheet's state: which photo is being reported and whether the request is running. */
class ReportState {
    var target by mutableStateOf<ReportTarget?>(null)
    var sending: Boolean by mutableStateOf(false)

    fun open(newTarget: ReportTarget) {
        target = newTarget
    }
}

@Composable
fun rememberReportState(): ReportState = remember { ReportState() }

/**
 * The report bottom sheet (reason, optional details) of one dormitory. Shows nothing until
 * [ReportState.open]. The outcome ("Report sent", "You have already reported this") appears in [snackbar].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportHost(state: ReportState, dormitoryId: UUID, snackbar: SnackbarHostState) {
    val container = appContainer()
    val context = LocalContext.current
    // The host outlives the sheet, so the snackbar still appears after the sheet has closed.
    val scope = rememberCoroutineScope()
    val target = state.target ?: return
    ModalBottomSheet(onDismissRequest = { if (!state.sending) state.target = null }) {
        ReportForm(
            sending = state.sending,
            onCancel = { state.target = null },
            onSend = { reason, details ->
                state.sending = true
                scope.launch {
                    val result = apiCall { container.api().moderation.createReport(dormitoryId, reportRequest(target, reason, details)) }
                    state.sending = false
                    state.target = null
                    snackbar.showSnackbar(context.getString(reportOutcomeRes(result)))
                }
            }
        )
    }
}

@Composable
private fun ReportForm(sending: Boolean, onCancel: () -> Unit, onSend: (ReportReason, String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var details by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.report_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.report_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.selectableGroup()) {
            for (option in reportReasons) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = reason == option, enabled = !sending, role = Role.RadioButton) { reason = option },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = reason == option, onClick = null, enabled = !sending)
                    Text(stringResource(option.label()), modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
        OutlinedTextField(
            value = details,
            onValueChange = { details = it.take(REPORT_DETAILS_MAX) },
            label = { Text(stringResource(R.string.report_details)) },
            enabled = !sending,
            minLines = 2,
            maxLines = 5,
            supportingText = { Text("${details.length} / $REPORT_DETAILS_MAX") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sending) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            TextButton(onClick = onCancel, enabled = !sending) { Text(stringResource(R.string.action_cancel)) }
            Button(onClick = { reason?.let { onSend(it, details) } }, enabled = reason != null && !sending) {
                Text(stringResource(R.string.report_send))
            }
        }
    }
}

/** A 48 dp flag button on a dark scrim, readable over any photo. */
@Composable
fun ReportFlagButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = flagIcon,
            contentDescription = stringResource(R.string.report_action),
            tint = Color.White,
            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = SCRIM_ALPHA)).padding(6.dp)
        )
    }
}

/** Simple outline flag (the app has no icon library). */
private val flagIcon: ImageVector by lazy {
    ImageVector.Builder("flag", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 3f)
            lineTo(6f, 21f)
            moveTo(6f, 4f)
            lineTo(19f, 4f)
            lineTo(15.5f, 8.5f)
            lineTo(19f, 13f)
            lineTo(6f, 13f)
        }
    }.build()
}
