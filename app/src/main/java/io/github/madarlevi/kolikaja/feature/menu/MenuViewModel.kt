// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.api.models.MealSummary
import io.github.madarlevi.kolikaja.api.models.Menu
import io.github.madarlevi.kolikaja.api.models.RatingRequest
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
import java.time.LocalDate
import java.util.UUID

data class MenuUiState(
    val selected: LocalDate,
    /** The menus of the week that contains [selected]. */
    val menus: Loadable<List<Menu>> = Loadable.Loading,
    /** Meal periods the member hides (setting of the dormitory membership). */
    val hidden: Set<MealPeriod> = emptySet(),
    val refreshing: Boolean = false,
    /** Optimistic ratings by meal ID until the server confirms them. */
    val pending: Map<UUID, Int?> = emptyMap()
)

sealed interface MenuEvent {
    data class Saved(val mealId: UUID, val value: Int, val previous: Int?) : MenuEvent

    data object Removed : MenuEvent

    data class Failed(val error: ApiError) : MenuEvent
}

/**
 * The menu of one day. Menus are loaded one week at a time (`listMenus` from Monday to Sunday) and kept per
 * week, so moving between days of a loaded week needs no request. The selected date is saved in [saved].
 */
class MenuViewModel(
    private val container: AppContainer,
    private val dormitoryId: UUID,
    private val saved: SavedStateHandle
) : ViewModel() {
    private val cache = mutableMapOf<LocalDate, List<Menu>>()
    private val mutableState = MutableStateFlow(MenuUiState(selected = savedDate() ?: LocalDate.now()))
    val state: StateFlow<MenuUiState> = mutableState.asStateFlow()
    private val eventChannel = Channel<MenuEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        loadWeek(mutableState.value.selected)
        loadPreferences()
    }

    private fun savedDate(): LocalDate? = saved.get<String>(SELECTED_KEY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun select(date: LocalDate) {
        saved[SELECTED_KEY] = date.toString()
        mutableState.update { it.copy(selected = date) }
        loadWeek(date)
    }

    fun retry() = loadWeek(mutableState.value.selected)

    fun refresh() {
        mutableState.update { it.copy(refreshing = true) }
        loadWeek(mutableState.value.selected, refresh = true)
        loadPreferences()
    }

    /** The hidden periods are a setting; reload them whenever the menu comes back to the front. */
    fun loadPreferences() {
        viewModelScope.launch {
            val result = apiCall { container.api().me.getMyDormitoryPreferences(dormitoryId) }
            if (result is ApiResult.Ok) mutableState.update { it.copy(hidden = result.value.hiddenMealPeriods) }
        }
    }

    /** Shows the cached week of the selected date; false when it is not loaded yet. */
    private fun publish(): Boolean {
        val menus = cache[weekStart(mutableState.value.selected)] ?: return false
        mutableState.update { it.copy(menus = Loadable.Ready(menus), refreshing = false) }
        return true
    }

    private fun loadWeek(date: LocalDate, refresh: Boolean = false) {
        val start = weekStart(date)
        if (!refresh) {
            if (publish()) return
            mutableState.update { it.copy(menus = Loadable.Loading) }
        }
        viewModelScope.launch {
            when (val result = apiCall { container.api().menus.listMenus(dormitoryId, start, start.plusDays(WEEK_LAST_DAY)) }) {
                is ApiResult.Ok -> {
                    if (refresh) cache.clear()
                    cache[start] = result.value.data
                    mutableState.update { it.copy(pending = emptyMap()) }
                    publish()
                }
                is ApiResult.Err -> if (weekStart(mutableState.value.selected) == start) {
                    mutableState.update { it.copy(menus = Loadable.Failed(result.error), refreshing = false) }
                }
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
                        refresh()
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
        cache.keys.toList().forEach { week -> cache[week] = cache.getValue(week).updateMeal(mealId, change) }
        mutableState.update { it.copy(pending = it.pending - mealId) }
        publish()
    }

    private companion object {
        const val SELECTED_KEY = "selected-date"
        const val WEEK_LAST_DAY = 6L
    }
}

internal fun List<Menu>.updateMeal(mealId: UUID, change: (MealSummary) -> MealSummary): List<Menu> =
    map { menu -> menu.copy(meals = menu.meals.map { if (it.id == mealId) change(it) else it }) }
