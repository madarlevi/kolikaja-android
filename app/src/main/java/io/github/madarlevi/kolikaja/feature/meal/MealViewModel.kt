// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.RatingRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationValue
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import io.github.madarlevi.kolikaja.core.ui.Loadable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID

class MealViewModel(private val container: AppContainer, private val dormitoryId: UUID, private val mealId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow<Loadable<MealDetail>>(Loadable.Loading)
    val state: StateFlow<Loadable<MealDetail>> = mutableState.asStateFlow()
    private val errorChannel = Channel<ApiError>(Channel.BUFFERED)
    val errors = errorChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableState.value = when (val r = apiCall { container.api().meals.getMeal(dormitoryId, mealId) }) {
                is ApiResult.Ok -> Loadable.Ready(r.value)
                is ApiResult.Err -> Loadable.Failed(r.error)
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

    private fun act(block: suspend () -> ApiResult<*>) {
        viewModelScope.launch {
            val result = block()
            if (result is ApiResult.Err) errorChannel.send(result.error)
            load()
        }
    }
}
