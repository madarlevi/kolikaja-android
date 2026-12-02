// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.Comment
import io.github.madarlevi.kolikaja.api.models.ReportTargetType
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val HTTP_CONFLICT = 409

/** The snackbar text of a failed comment action; `409` is the 15-minute edit window. */
@StringRes
fun commentErrorRes(error: ApiError): Int =
    if (error.status == HTTP_CONFLICT) R.string.comment_edit_expired else error.messageRes()

/** Comments of the meal; not shown at all when the dormitory turned them off. */
@Composable
fun CommentsSection(vm: CommentsViewModel, onReport: (ReportTarget) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    if (state.disabled) return
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Comment?>(null) }
    Text(
        stringResource(R.string.comments_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
    NewComment(busy = state.busy, onSend = vm::add)
    when {
        state.loading -> Text(stringResource(R.string.loading), color = LocalKoliKajaColors.current.textMuted)
        state.error != null -> TextButton(onClick = vm::load) { Text(stringResource(R.string.action_retry)) }
        state.comments.isEmpty() -> Text(stringResource(R.string.comments_empty), color = LocalKoliKajaColors.current.textMuted)
    }
    val now = remember(state.comments) { OffsetDateTime.now() }
    state.comments.forEach { comment ->
        HorizontalDivider()
        CommentItem(
            comment = comment,
            actions = CommentActions(
                canEdit = canEditComment(comment.permissions.canEdit, comment.createdAt, now),
                editing = editing == comment.id.toString(),
                busy = state.busy
            ),
            handlers = CommentHandlers(
                onEdit = { editing = comment.id.toString() },
                onSave = { text -> vm.edit(comment, text) { editing = null } },
                onCancel = { editing = null },
                onDelete = { deleting = comment },
                onReport = { onReport(ReportTarget(ReportTargetType.COMMENT, comment.id)) }
            )
        )
    }
    if (state.nextCursor != null) {
        TextButton(onClick = vm::loadMore, enabled = !state.busy) { Text(stringResource(R.string.comments_more)) }
    }
    deleting?.let { comment ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.comment_delete_title)) },
            text = { Text(stringResource(R.string.comment_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(comment)
                    deleting = null
                }) { Text(stringResource(R.string.comment_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun NewComment(busy: Boolean, onSend: (String, () -> Unit) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(COMMENT_MAX) },
        label = { Text(stringResource(R.string.comment_hint)) },
        minLines = 2,
        maxLines = 6,
        enabled = !busy,
        supportingText = { Text("${text.trim().length} / $COMMENT_MAX") },
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = { onSend(text) { text = "" } }, enabled = !busy && isCommentBodyValid(text)) {
        Text(stringResource(R.string.comment_send))
    }
}

private data class CommentActions(val canEdit: Boolean, val editing: Boolean, val busy: Boolean)

private data class CommentHandlers(
    val onEdit: () -> Unit,
    val onSave: (String) -> Unit,
    val onCancel: () -> Unit,
    val onDelete: () -> Unit,
    val onReport: () -> Unit
)

@Composable
private fun CommentItem(comment: Comment, actions: CommentActions, handlers: CommentHandlers) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(locale) }
    val muted = LocalKoliKajaColors.current.textMuted
    val author = comment.author.displayName ?: stringResource(R.string.photo_author_deleted)
    val edited = if (comment.editedAt != null) " · " + stringResource(R.string.comment_edited) else ""
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(author, style = MaterialTheme.typography.labelLarge)
        Text(comment.createdAt.format(format) + edited, color = muted, style = MaterialTheme.typography.labelSmall)
        if (actions.editing) {
            EditComment(comment.body, actions.busy, handlers.onSave, handlers.onCancel)
        } else {
            Text(comment.body, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (actions.canEdit) TextButton(onClick = handlers.onEdit) { Text(stringResource(R.string.comment_edit)) }
                if (comment.permissions.canDelete) TextButton(onClick = handlers.onDelete) { Text(stringResource(R.string.comment_delete)) }
                if (comment.permissions.canReport) TextButton(onClick = handlers.onReport) { Text(stringResource(R.string.report_action)) }
            }
        }
    }
}

@Composable
private fun EditComment(initial: String, busy: Boolean, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(COMMENT_MAX) },
        enabled = !busy,
        minLines = 2,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth()
    )
    Row {
        TextButton(onClick = onCancel, enabled = !busy) { Text(stringResource(R.string.action_cancel)) }
        Button(onClick = { onSave(text) }, enabled = !busy && isCommentBodyValid(text)) { Text(stringResource(R.string.comment_save)) }
    }
}
