// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.MealCoverMode
import io.github.madarlevi.kolikaja.api.models.Photo
import io.github.madarlevi.kolikaja.api.models.SetMealCoverRequest
import io.github.madarlevi.kolikaja.api.models.SetStockPhotoRequest
import io.github.madarlevi.kolikaja.api.models.StockPhotoCandidate
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.Loadable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Which meal and dish the picker works on. */
data class PickerTarget(val dormitoryId: UUID, val mealId: UUID, val dishName: String)

data class PickerState(
    val photos: Loadable<List<Photo>> = Loadable.Loading,
    /** Internet sources the dormitory uses and the instance offers, in the dormitory's order; empty: no internet photos. */
    val sources: List<StockPhotoSource> = emptyList(),
    val source: StockPhotoSource? = null,
    val results: Loadable<List<StockPhotoCandidate>>? = null,
    val busy: Boolean = false
)

sealed interface PickerEvent {
    /** The cover or the internet photo changed; the meal should be reloaded. */
    data object Changed : PickerEvent

    data class Failed(val error: ApiError) : PickerEvent
}

/** Photo picker of a meal for moderators and administrators (cover photo, internet photo, automatic, none). */
class CoverPickerViewModel(private val container: AppContainer, private val target: PickerTarget) : ViewModel() {
    private val mutableState = MutableStateFlow(PickerState())
    val state: StateFlow<PickerState> = mutableState.asStateFlow()
    private val eventChannel = Channel<PickerEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        loadPhotos()
        loadSources()
    }

    fun loadPhotos() {
        viewModelScope.launch {
            val result = apiCall { container.api().photos.listMealPhotos(target.dormitoryId, target.mealId) }
            val photos = when (result) {
                is ApiResult.Ok -> Loadable.Ready(result.value.data.filter { it.status == Photo.Status.READY && it.urls != null })
                is ApiResult.Err -> Loadable.Failed(result.error)
            }
            mutableState.update { it.copy(photos = photos) }
        }
    }

    private fun loadSources() {
        viewModelScope.launch {
            val dormitory = apiCall { container.api().dormitories.getDormitory(target.dormitoryId) }
            val meta = apiCall { container.api().meta.getInstanceMeta() }
            if (dormitory is ApiResult.Ok && meta is ApiResult.Ok) {
                val settings = dormitory.value.settings
                val usable = if (settings.photosEnabled && settings.stockPhotosEnabled) {
                    settings.stockPhotoSources.filter { it in meta.value.stockPhotoSourcesAvailable }
                } else {
                    emptyList()
                }
                mutableState.update { it.copy(sources = usable, source = usable.firstOrNull()) }
            }
        }
    }

    fun selectSource(source: StockPhotoSource) = mutableState.update { it.copy(source = source, results = null) }

    fun search(query: String) {
        val text = query.trim()
        val source = mutableState.value.source
        if (text.isEmpty() || source == null) return
        mutableState.update { it.copy(results = Loadable.Loading) }
        viewModelScope.launch {
            val result = apiCall { container.api().menus.searchStockPhotos(target.dormitoryId, text, source) }
            val results = when (result) {
                is ApiResult.Ok -> Loadable.Ready(result.value.data)
                is ApiResult.Err -> Loadable.Failed(result.error)
            }
            mutableState.update { it.copy(results = results) }
        }
    }

    fun useUserPhoto(photo: Photo) = change { cover(MealCoverMode.PHOTO, photo.id) }

    fun useNoPhoto() = change { cover(MealCoverMode.NONE) }

    /** The community review chooses the cover and the server chooses the internet photo again. */
    fun useAutomatic() = change { cover(MealCoverMode.AUTO).andThen { stock(SetStockPhotoRequest.Mode.AUTO) } }

    /** Search words replace the automatic ones for this dish; an empty text clears them. */
    fun saveSearchWords(words: String) = change { stock(SetStockPhotoRequest.Mode.AUTO, words = words.trim().ifEmpty { null }) }

    /** Chooses an internet photo; a meal whose cover is `none` or a pinned photo is switched back to `auto` so it shows. */
    fun useStockPhoto(candidate: StockPhotoCandidate, coverMode: MealCoverMode) = change {
        val chosen = stock(SetStockPhotoRequest.Mode.PHOTO, candidate.source, candidate.sourceId)
        if (coverMode == MealCoverMode.AUTO) chosen else chosen.andThen { cover(MealCoverMode.AUTO) }
    }

    private suspend fun cover(mode: MealCoverMode, photoId: UUID? = null): ApiResult<*> =
        apiCall { container.api().photos.setMealCover(target.dormitoryId, target.mealId, SetMealCoverRequest(mode, photoId)) }

    private suspend fun stock(
        mode: SetStockPhotoRequest.Mode,
        source: StockPhotoSource? = null,
        sourceId: String? = null,
        words: String? = null
    ): ApiResult<*> = apiCall {
        container.api().menus.setStockPhoto(
            target.dormitoryId,
            SetStockPhotoRequest(target.dishName, mode, source = source, sourceId = sourceId, searchWords = words)
        )
    }

    private suspend fun ApiResult<*>.andThen(next: suspend () -> ApiResult<*>): ApiResult<*> = if (this is ApiResult.Ok) next() else this

    private fun change(block: suspend () -> ApiResult<*>) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = block()
            mutableState.update { it.copy(busy = false) }
            eventChannel.send(if (result is ApiResult.Err) PickerEvent.Failed(result.error) else PickerEvent.Changed)
        }
    }
}
