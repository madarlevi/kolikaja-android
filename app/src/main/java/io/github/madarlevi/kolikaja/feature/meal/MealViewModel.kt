// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.Photo
import io.github.madarlevi.kolikaja.api.models.PhotoVoteRequest
import io.github.madarlevi.kolikaja.api.models.PhotoVoteValue
import io.github.madarlevi.kolikaja.api.models.RatingRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationValue
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import io.github.madarlevi.kolikaja.core.photo.PreparedImage
import io.github.madarlevi.kolikaja.core.photo.photoPart
import io.github.madarlevi.kolikaja.core.photo.prepareUploadImage
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.VoteAction
import io.github.madarlevi.kolikaja.core.ui.voteAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/** One-time messages for the screen (snackbars). */
sealed interface MealEvent {
    data class Failed(val error: ApiError) : MealEvent

    data object PhotoUploaded : MealEvent

    /** The chosen file is not a picture the phone can decode. */
    data object PhotoUnreadable : MealEvent
}

/** Progress of a photo upload. */
sealed interface UploadState {
    data object Idle : UploadState

    /** Decoding, turning upright, downscaling and re-encoding on the phone. */
    data object Preparing : UploadState

    data class Uploading(val percent: Int) : UploadState
}

/** The meal photos so far and the cursor of the next page. */
data class Gallery(val photos: List<Photo>, val nextCursor: String?)

class MealViewModel(private val container: AppContainer, private val dormitoryId: UUID, private val mealId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow<Loadable<MealDetail>>(Loadable.Loading)
    val state: StateFlow<Loadable<MealDetail>> = mutableState.asStateFlow()
    private val mutableGallery = MutableStateFlow<Loadable<Gallery>>(Loadable.Loading)
    val gallery: StateFlow<Loadable<Gallery>> = mutableGallery.asStateFlow()
    private val mutableUpload = MutableStateFlow<UploadState>(UploadState.Idle)
    val upload: StateFlow<UploadState> = mutableUpload.asStateFlow()
    private val mutableVoting = MutableStateFlow<Set<UUID>>(emptySet())

    /** Photos whose vote request is running (their buttons are disabled). */
    val voting: StateFlow<Set<UUID>> = mutableVoting.asStateFlow()
    private val eventChannel = Channel<MealEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    /** The id of the signed-in user, to hide the vote buttons on their own photos. */
    val currentUserId: String? get() = container.sessionManager.state.value.session?.userId

    init {
        load()
        loadPhotos()
    }

    fun load() {
        viewModelScope.launch {
            mutableState.value = when (val r = apiCall { container.api().meals.getMeal(dormitoryId, mealId) }) {
                is ApiResult.Ok -> Loadable.Ready(r.value)
                is ApiResult.Err -> Loadable.Failed(r.error)
            }
        }
    }

    fun loadPhotos() {
        viewModelScope.launch {
            mutableGallery.value = when (val r = apiCall { container.api().photos.listMealPhotos(dormitoryId, mealId) }) {
                is ApiResult.Ok -> Loadable.Ready(Gallery(r.value.data, r.value.nextCursor))
                is ApiResult.Err -> Loadable.Failed(r.error)
            }
        }
    }

    fun loadMorePhotos() {
        val current = (mutableGallery.value as? Loadable.Ready)?.value ?: return
        val cursor = current.nextCursor ?: return
        viewModelScope.launch {
            when (val r = apiCall { container.api().photos.listMealPhotos(dormitoryId, mealId, cursor) }) {
                is ApiResult.Ok -> mutableGallery.value = Loadable.Ready(Gallery(current.photos + r.value.data, r.value.nextCursor))
                is ApiResult.Err -> eventChannel.send(MealEvent.Failed(r.error))
            }
        }
    }

    fun rate(value: Int) = act { apiCall { container.api().meals.putMyRating(dormitoryId, mealId, RatingRequest(value)) } }

    fun deleteRating() = act { apiCallNoContent { container.api().meals.deleteMyRating(dormitoryId, mealId) } }

    /** Tapping the current recommendation again withdraws it. */
    fun recommend(value: RecommendationValue, current: RecommendationValue?) = act {
        if (value == current) {
            apiCallNoContent { container.api().meals.deleteMyRecommendation(dormitoryId, mealId) }
        } else {
            apiCall { container.api().meals.putMyRecommendation(dormitoryId, mealId, RecommendationRequest(value)) }
        }
    }

    /** Tapping the thumbs up or down: sets that vote, or takes the vote back when it is already the active one. */
    fun vote(photo: Photo, tapped: PhotoVoteValue) {
        if (photo.id in mutableVoting.value) return
        mutableVoting.value += photo.id
        viewModelScope.launch {
            try {
                val photos = container.api().photos
                val result: ApiResult<Any> = when (val action = voteAction(photo.review.myVote, tapped)) {
                    is VoteAction.Set -> apiCall { photos.votePhoto(dormitoryId, photo.id, PhotoVoteRequest(action.value)) }
                    VoteAction.Clear -> apiCallNoContent { photos.deletePhotoVote(dormitoryId, photo.id) }
                }
                if (result is ApiResult.Err) eventChannel.send(MealEvent.Failed(result.error))
                // Counts, the state of the photo and the cover may all have changed.
                loadPhotos()
                load()
            } finally {
                mutableVoting.value -= photo.id
            }
        }
    }

    /**
     * Prepares the picture at [source] (downscale, JPEG without metadata) and uploads it. [temporary] is a
     * camera file that is deleted afterwards, like the re-encoded copy. One upload at a time.
     */
    fun uploadPhoto(source: Uri, temporary: File? = null) {
        if (mutableUpload.value != UploadState.Idle) {
            temporary?.delete()
            return
        }
        mutableUpload.value = UploadState.Preparing
        viewModelScope.launch {
            var prepared: PreparedImage? = null
            try {
                prepared = runCatching { prepareUploadImage(container.application, source) }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()
                if (prepared == null) {
                    eventChannel.send(MealEvent.PhotoUnreadable)
                } else {
                    sendPhoto(prepared)
                }
            } finally {
                prepared?.file?.delete()
                temporary?.delete()
                mutableUpload.value = UploadState.Idle
            }
        }
    }

    private suspend fun sendPhoto(prepared: PreparedImage) {
        mutableUpload.value = UploadState.Uploading(0)
        val part = photoPart(prepared.file) { mutableUpload.value = UploadState.Uploading(it) }
        when (val r = apiCall { container.api().photos.createPhotoUpload(dormitoryId, mealId, part) }) {
            is ApiResult.Ok -> {
                eventChannel.send(MealEvent.PhotoUploaded)
                loadPhotos()
                load()
            }
            is ApiResult.Err -> eventChannel.send(MealEvent.Failed(r.error))
        }
    }

    private fun act(block: suspend () -> ApiResult<*>) {
        viewModelScope.launch {
            val result = block()
            if (result is ApiResult.Err) eventChannel.send(MealEvent.Failed(result.error))
            load()
        }
    }
}
