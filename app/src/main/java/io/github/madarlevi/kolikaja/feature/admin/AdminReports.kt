// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.Report
import io.github.madarlevi.kolikaja.api.models.ReportResolution
import io.github.madarlevi.kolikaja.api.models.ReportStatus
import io.github.madarlevi.kolikaja.api.models.ReportTargetType
import io.github.madarlevi.kolikaja.api.models.ResolveReportRequest
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.report.label
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.resolvePhotoUrl
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.util.UUID

private fun reportsFetcher(container: AppContainer, dormitoryId: UUID, status: ReportStatus): Fetcher<Report> =
    { cursor ->
        when (val r = apiCall { container.api().moderation.listReports(dormitoryId, status, cursor) }) {
            is ApiResult.Ok -> ApiResult.Ok(Page(r.value.data, r.value.nextCursor))
            is ApiResult.Err -> r
        }
    }

/** The reports of a dormitory with one status (the open queue first, oldest first, as the server orders it). */
class ReportsViewModel(
    private val container: AppContainer,
    private val dormitoryId: UUID,
    private val status: ReportStatus
) : PagedViewModel<Report>(reportsFetcher(container, dormitoryId, status)) {
    /** Removes the content ([ReportResolution.CONTENT_REMOVED]) or keeps it ([ReportResolution.DISMISSED]). */
    fun resolve(report: Report, resolution: ReportResolution) = act(
        { apiCall { container.api().moderation.resolveReport(dormitoryId, report.id, ResolveReportRequest(resolution)) } }
    ) { list, resolved ->
        if (status == ReportStatus.OPEN) list.filter { it.id != report.id } else list.map { if (it.id == resolved.id) resolved else it }
    }
}

@StringRes
private fun ReportTargetType.targetLabel(): Int = when (this) {
    ReportTargetType.COMMENT -> R.string.admin_target_comment
    ReportTargetType.PHOTO -> R.string.admin_target_photo
    ReportTargetType.STOCK_PHOTO -> R.string.admin_target_stock_photo
    ReportTargetType.USER -> R.string.admin_target_user
}

@Composable
fun AdminReportsScreen(dormitoryId: String, onBack: () -> Unit) {
    var showOpen by rememberSaveable { mutableStateOf(true) }
    val status = if (showOpen) ReportStatus.OPEN else ReportStatus.RESOLVED
    val vm = appViewModel(key = "reports-$dormitoryId-$status") { ReportsViewModel(it, UUID.fromString(dormitoryId), status) }
    PagedScreen(
        title = stringResource(R.string.admin_reports),
        onBack = onBack,
        vm = vm,
        emptyText = stringResource(R.string.admin_reports_empty),
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val open = stringResource(R.string.admin_reports_open)
                val done = stringResource(R.string.admin_reports_done)
                FilterChip(selected = showOpen, onClick = { showOpen = true }, label = { Text(open) })
                FilterChip(selected = !showOpen, onClick = { showOpen = false }, label = { Text(done) })
            }
        }
    ) { report, busy -> ReportCard(report, dormitoryId, busy, vm::resolve) }
}

@Composable
private fun ReportCard(report: Report, dormitoryId: String, busy: Boolean, onResolve: (Report, ReportResolution) -> Unit) {
    val muted = LocalKoliKajaColors.current.textMuted
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(
                    R.string.admin_report_line,
                    stringResource(report.targetType.targetLabel()),
                    stringResource(report.reason.label())
                ),
                style = MaterialTheme.typography.titleSmall
            )
            report.reporter.displayName?.let {
                Text(stringResource(R.string.admin_report_by, it), color = muted, style = MaterialTheme.typography.labelSmall)
            }
            val targetId = report.targetId
            if (report.targetType == ReportTargetType.PHOTO && targetId != null) ReportedPhoto(dormitoryId, targetId)
            report.contentSnapshot?.let { Text(it, maxLines = SNAPSHOT_LINES, style = MaterialTheme.typography.bodyMedium) }
            report.details?.let { Text(it, color = muted, style = MaterialTheme.typography.bodySmall) }
            if (report.status == ReportStatus.OPEN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onResolve(report, ReportResolution.CONTENT_REMOVED) }, enabled = !busy) {
                        Text(stringResource(R.string.admin_report_remove))
                    }
                    OutlinedButton(onClick = { onResolve(report, ReportResolution.DISMISSED) }, enabled = !busy) {
                        Text(stringResource(R.string.admin_report_keep))
                    }
                }
            } else {
                Text(stringResource(report.resolution.resolutionLabel()), color = muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@StringRes
private fun ReportResolution?.resolutionLabel(): Int = when (this) {
    ReportResolution.CONTENT_REMOVED -> R.string.admin_report_removed
    ReportResolution.DISMISSED -> R.string.admin_report_kept
    ReportResolution.USER_SANCTIONED -> R.string.admin_report_sanctioned
    ReportResolution.NO_ACTION, null -> R.string.admin_report_closed
}

/** The reported user photo (thumbnail through the authenticated image loader). */
@Composable
private fun ReportedPhoto(dormitoryId: String, photoId: UUID) {
    val container = appContainer()
    val url by produceState<String?>(null, photoId) {
        val result = apiCall { container.api().photos.getPhoto(UUID.fromString(dormitoryId), photoId) }
        value = (result as? ApiResult.Ok)?.value?.urls?.let { resolvePhotoUrl(container.sessionManager.state.value.serverUrl, it.thumb) }
    }
    url?.let {
        AsyncImage(
            model = it,
            contentDescription = null,
            imageLoader = container.photoImageLoader,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 160.dp, height = 100.dp).clip(RoundedCornerShape(8.dp))
        )
    }
}

private const val SNAPSHOT_LINES = 8
