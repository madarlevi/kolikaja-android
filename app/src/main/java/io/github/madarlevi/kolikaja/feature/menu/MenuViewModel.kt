// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.DayMenus
import io.github.madarlevi.kolikaja.api.models.MealSummary
import io.github.madarlevi.kolikaja.api.models.Menu
import io.github.madarlevi.kolikaja.api.models.RatingRequest
import io.github.madarlevi.kolikaja.api.models.WeekMenus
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MenuUiState(
    val tab: Int = 0,
    val today: Loadable<DayMenus> = Loadable.Loading,
    val week: Loadable<WeekMenus> = Loadable.Loading,
    val refreshing: Boolean = false,
    /** Optimistic ratings by meal ID until the server confirms them. */
    val pending: Map<UUID, Int?> = emptyMap()
)

sealed interface MenuEvent {
    data class Saved(val mealId: UUID, val value: Int, val previous: Int?) : MenuEvent

    data object Removed : MenuEvent

    data class Failed(val error: ApiError) : MenuEvent
}

class MenuViewModel(private val container: AppContainer, private val dormitoryId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow(MenuUiState())
    val state: StateFlow<MenuUiState> = mutableState.asStateFlow()
    private val eventChannel = Channel<MenuEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun selectTab(tab: Int) = mutableState.update { it.copy(tab = tab) }

    fun load(refresh: Boolean = false) {
        mutableState.update {
            if (refresh) it.copy(refreshing = true) else it.copy(today = Loadable.Loading, week = Loadable.Loading)
        }
        viewModelScope.launch {
            val today = apiCall { container.api().menus.getTodayMenus(dormitoryId) }
            val week = apiCall { container.api().menus.getWeekMenus(dormitoryId) }
            mutableState.update {
                it.copy(
                    today = today.toLoadable(),
                    week = week.toLoadable(),
                    refreshing = false,
                    pending = emptyMap()
                )
            }
        }
    }

    /** One tap saves (optimistic); the server's statistics replace the old ones. */
    fun rate(meal: MealSummary, value: Int) {
        val previous = currentRating(meal)
        mutableState.update { it.copy(pending = it.pending + (meal.id to value)) }
        viewModelScope.launch {
            when (val result = apiCall { container.api().meals.putMyRating(dormitoryId, meal.id, RatingRequest(value)) }) {
                is ApiResult.Ok -> {
                    applyMeal(meal.id) { it.copy(myRating = value, stats = result.value.stats) }
                    eventChannel.send(MenuEvent.Saved(meal.id, value, previous))
                }
                is ApiResult.Err -> {
                    mutableState.update { it.copy(pending = it.pending - meal.id) }
                    eventChannel.send(MenuEvent.Failed(result.error))
                }
            }
        }
    }

    /** Undo of the last rating: restores the previous value or deletes the rating. */
    fun undo(mealId: UUID, previous: Int?) {
        mutableState.update { it.copy(pending = it.pending + (mealId to previous)) }
        viewModelScope.launch {
            val api = container.api().meals
            if (previous == null) {
                when (val result = apiCallNoContent { api.deleteMyRating(dormitoryId, mealId) }) {
                    is ApiResult.Ok -> {
                        applyMeal(mealId) { it.copy(myRating = null) }
                        eventChannel.send(MenuEvent.Removed)
                        load(refresh = true)
                    }
                    is ApiResult.Err -> eventChannel.send(MenuEvent.Failed(result.error))
                }
            } else {
                when (val result = apiCall { api.putMyRating(dormitoryId, mealId, RatingRequest(previous)) }) {
                    is ApiResult.Ok -> applyMeal(mealId) { it.copy(myRating = previous, stats = result.value.stats) }
                    is ApiResult.Err -> eventChannel.send(MenuEvent.Failed(result.error))
                }
            }
        }
    }

    fun currentRating(meal: MealSummary): Int? {
        val pending = state.value.pending
        return if (pending.containsKey(meal.id)) pending[meal.id] else meal.myRating
    }

    private fun applyMeal(mealId: UUID, change: (MealSummary) -> MealSummary) {
        mutableState.update { s ->
            s.copy(
                today = s.today.map { day -> day.copy(menus = day.menus.updateMeal(mealId, change)) },
                week = s.week.map { week -> week.copy(days = week.days.map { d -> d.copy(menus = d.menus.updateMeal(mealId, change)) }) },
                pending = s.pending - mealId
            )
        }
    }
}

internal fun List<Menu>.updateMeal(mealId: UUID, change: (MealSummary) -> MealSummary): List<Menu> =
    map { menu -> menu.copy(meals = menu.meals.map { if (it.id == mealId) change(it) else it }) }

internal fun <T> ApiResult<T>.toLoadable(): Loadable<T> = when (this) {
    is ApiResult.Ok -> Loadable.Ready(value)
    is ApiResult.Err -> Loadable.Failed(error)
}

internal fun <T> Loadable<T>.map(transform: (T) -> T): Loadable<T> = when (this) {
    is Loadable.Ready -> Loadable.Ready(transform(value))
    else -> this
}
