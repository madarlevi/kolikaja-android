// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.Photo
import io.github.madarlevi.kolikaja.api.models.PhotoReview
import io.github.madarlevi.kolikaja.api.models.PhotoVoteValue
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.report.userPhotoTarget
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.PhotoFrame
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.canVote
import io.github.madarlevi.kolikaja.core.ui.resolvePhotoUrl
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.io.File
import java.util.UUID

/**
 * "Upload photo" (Android photo picker, no storage permission) and "Take photo" (the camera app writes into
 * a cache file shared through a FileProvider; the app needs no camera permission) with the upload progress.
 */
@Composable
fun PhotoUploadSection(upload: UploadState, onPhoto: (Uri, File?) -> Unit, onNoCamera: () -> Unit) {
    val context = LocalContext.current
    var cameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhoto(uri, null)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = cameraPath?.let { File(it) }
        cameraPath = null
        if (file != null) {
            if (taken) onPhoto(Uri.fromFile(file), file) else file.delete()
        }
    }
    val busy = upload != UploadState.Idle
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !busy
            ) { Text(stringResource(R.string.photo_upload)) }
            OutlinedButton(
                onClick = {
                    val file = File(File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }, "capture-${UUID.randomUUID()}.jpg")
                    cameraPath = file.path
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    try {
                        camera.launch(uri)
                    } catch (e: ActivityNotFoundException) {
                        file.delete()
                        cameraPath = null
                        onNoCamera()
                    }
                },
                enabled = !busy
            ) { Text(stringResource(R.string.photo_take)) }
        }
        when (upload) {
            UploadState.Idle -> Unit
            UploadState.Preparing -> {
                Text(stringResource(R.string.photo_preparing), style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            is UploadState.Uploading -> {
                Text(stringResource(R.string.photo_uploading, upload.percent), style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { upload.percent / PERCENT }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The photos of the meal, each with author, review chip, vote buttons and report flag. */
@Composable
fun PhotoGallery(
    gallery: Loadable<Gallery>,
    currentUserId: String?,
    voting: Set<UUID>,
    onVote: (Photo, PhotoVoteValue) -> Unit,
    onReport: (ReportTarget) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit
) {
    Text(stringResource(R.string.photos_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    when (gallery) {
        Loadable.Loading -> Text(stringResource(R.string.loading), color = LocalKoliKajaColors.current.textMuted)
        is Loadable.Failed -> ErrorState(gallery.error, onRetry)
        is Loadable.Ready -> {
            if (gallery.value.photos.isEmpty()) {
                Text(stringResource(R.string.photos_empty), color = LocalKoliKajaColors.current.textMuted)
            }
            gallery.value.photos.forEach { photo ->
                GalleryPhoto(photo, canVote(photo.author.id.toString(), currentUserId), photo.id in voting, onVote, onReport)
            }
            if (gallery.value.nextCursor != null) {
                TextButton(onClick = onMore) { Text(stringResource(R.string.photos_more)) }
            }
        }
    }
}

@Composable
private fun GalleryPhoto(
    photo: Photo,
    votable: Boolean,
    voting: Boolean,
    onVote: (Photo, PhotoVoteValue) -> Unit,
    onReport: (ReportTarget) -> Unit
) {
    val container = appContainer()
    val url = photo.urls?.let { resolvePhotoUrl(container.sessionManager.state.value.serverUrl, it.medium) }
    val author = photo.author.displayName ?: stringResource(R.string.photo_author_deleted)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (url != null) {
            PhotoFrame(
                model = url,
                name = stringResource(R.string.photo_by, author),
                loader = container.photoImageLoader,
                badge = stringResource(R.string.photo_badge_user),
                showGlobe = false,
                background = MaterialTheme.colorScheme.surfaceVariant,
                onReport = if (photo.permissions.canReport) ({ onReport(userPhotoTarget(photo.id)) }) else null,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.photo_by, author), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            ReviewChip(photo.review.state)
        }
        if (votable) VoteButtons(photo, voting, onVote)
    }
}

@Composable
private fun ReviewChip(state: PhotoReview.State) {
    val label = when (state) {
        PhotoReview.State.TRIAL -> R.string.photo_review_trial
        PhotoReview.State.APPROVED -> R.string.photo_review_approved
        PhotoReview.State.DECLINED -> R.string.photo_review_declined
    }
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** Thumbs up and down with the counts; the active vote is selected and tapping it again takes it back. */
@Composable
private fun VoteButtons(photo: Photo, voting: Boolean, onVote: (Photo, PhotoVoteValue) -> Unit) {
    val review = photo.review
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val like = stringResource(R.string.photo_vote_like, review.likes)
        val dislike = stringResource(R.string.photo_vote_dislike, review.dislikes)
        FilterChip(
            selected = review.myVote == PhotoVoteValue.LIKE,
            onClick = { onVote(photo, PhotoVoteValue.LIKE) },
            enabled = !voting,
            label = { Text("👍 ${review.likes}") },
            modifier = Modifier.semantics { contentDescription = like }
        )
        FilterChip(
            selected = review.myVote == PhotoVoteValue.DISLIKE,
            onClick = { onVote(photo, PhotoVoteValue.DISLIKE) },
            enabled = !voting,
            label = { Text("👎 ${review.dislikes}") },
            modifier = Modifier.semantics { contentDescription = dislike }
        )
    }
}

private const val CAMERA_DIR = "camera"
private const val PERCENT = 100f
