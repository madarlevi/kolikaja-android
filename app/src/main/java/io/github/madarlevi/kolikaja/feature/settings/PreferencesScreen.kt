// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.api.models.MemberPreferences
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.label
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import io.github.madarlevi.kolikaja.feature.menu.periodOrder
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(dormitoryId: String, onBack: () -> Unit) {
    val vm = appViewModel(key = "prefs-$dormitoryId") { PreferencesViewModel(it, UUID.fromString(dormitoryId)) }
    val state by vm.hidden.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm) { vm.errorEvents.collect { snackbar.showSnackbar(context.getString(it.messageRes())) } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_meal_preferences)) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (val s = state) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(s.error, vm::load, Modifier.padding(padding))
            is Loadable.Ready -> Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(stringResource(R.string.prefs_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.prefs_hint), color = LocalKoliKajaColors.current.textMuted)
                for (period in periodOrder) {
                    val visible = period !in s.value
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(value = visible, role = Role.Checkbox, onValueChange = { vm.setVisible(period, it) }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = visible, onCheckedChange = null)
                        Text(stringResource(period.label()), modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        }
    }
}
