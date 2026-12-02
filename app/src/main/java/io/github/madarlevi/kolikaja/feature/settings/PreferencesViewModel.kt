// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.api.models.MemberPreferences
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.feature.menu.withPeriodVisible
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID

/** The meal periods this member does not want to see in this dormitory (for example someone who only pays for dinner). */
class PreferencesViewModel(private val container: AppContainer, private val dormitoryId: UUID) : ViewModel() {
    private val mutableHidden = MutableStateFlow<Loadable<Set<MealPeriod>>>(Loadable.Loading)
    val hidden: StateFlow<Loadable<Set<MealPeriod>>> = mutableHidden.asStateFlow()
    private val errors = Channel<ApiError>(Channel.BUFFERED)
    val errorEvents = errors.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableHidden.value = when (val r = apiCall { container.api().me.getMyDormitoryPreferences(dormitoryId) }) {
                is ApiResult.Ok -> Loadable.Ready(r.value.hiddenMealPeriods)
                is ApiResult.Err -> Loadable.Failed(r.error)
            }
        }
    }

    /** Saves at once; the checkbox follows the server's answer. */
    fun setVisible(period: MealPeriod, visible: Boolean) {
        val current = (mutableHidden.value as? Loadable.Ready)?.value ?: return
        val next = withPeriodVisible(current, period, visible)
        mutableHidden.value = Loadable.Ready(next)
        viewModelScope.launch {
            val result = apiCall { container.api().me.updateMyDormitoryPreferences(dormitoryId, MemberPreferences(next)) }
            when (result) {
                is ApiResult.Ok -> mutableHidden.value = Loadable.Ready(result.value.hiddenMealPeriods)
                is ApiResult.Err -> {
                    mutableHidden.value = Loadable.Ready(current)
                    errors.send(result.error)
                }
            }
        }
    }
}
