// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import io.github.madarlevi.kolikaja.api.models.DormitorySettings
import io.github.madarlevi.kolikaja.api.models.DormitorySettingsInput
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import io.github.madarlevi.kolikaja.api.models.UpdateDormitoryRequest
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.displayName
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID

/** The settings of the dormitory and the sources the instance offers. */
data class AdminSettingsState(val settings: DormitorySettings, val available: List<StockPhotoSource>, val busy: Boolean = false)

/** The dormitory settings an administrator can change: comments, photos, uploads, internet photos and their sources. */
class AdminSettingsViewModel(private val container: AppContainer, private val dormitoryId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow<Loadable<AdminSettingsState>>(Loadable.Loading)
    val state: StateFlow<Loadable<AdminSettingsState>> = mutableState.asStateFlow()
    private val errors = Channel<ApiError>(Channel.BUFFERED)
    val errorEvents = errors.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.value = Loadable.Loading
        viewModelScope.launch {
            val dormitory = apiCall { container.api().dormitories.getDormitory(dormitoryId) }
            val meta = apiCall { container.api().meta.getInstanceMeta() }
            mutableState.value = when {
                dormitory is ApiResult.Err -> Loadable.Failed(dormitory.error)
                meta is ApiResult.Err -> Loadable.Failed(meta.error)
                dormitory is ApiResult.Ok && meta is ApiResult.Ok ->
                    Loadable.Ready(AdminSettingsState(dormitory.value.settings, meta.value.stockPhotoSourcesAvailable.toList()))
                else -> Loadable.Loading
            }
        }
    }

    fun update(change: DormitorySettingsInput) {
        val current = (mutableState.value as? Loadable.Ready)?.value ?: return
        if (current.busy) return
        mutableState.value = Loadable.Ready(current.copy(busy = true))
        viewModelScope.launch {
            val result = apiCall {
                container.api().dormitories.updateDormitory(dormitoryId, UpdateDormitoryRequest(settings = change))
            }
            when (result) {
                is ApiResult.Ok -> mutableState.value = Loadable.Ready(current.copy(settings = result.value.settings, busy = false))
                is ApiResult.Err -> {
                    mutableState.value = Loadable.Ready(current.copy(busy = false))
                    errors.send(result.error)
                }
            }
        }
    }

    /** Saves a new list of sources; the order of the list is the order the server tries them. */
    fun setSources(order: List<StockPhotoSource>) = update(DormitorySettingsInput(stockPhotoSources = order.toSet()))
}

@Composable
fun AdminSettingsScreen(dormitoryId: String, onBack: () -> Unit) {
    val vm = appViewModel(key = "admin-settings-$dormitoryId") { AdminSettingsViewModel(it, UUID.fromString(dormitoryId)) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm) { vm.errorEvents.collect { snackbar.showSnackbar(context.getString(it.messageRes())) } }
    AdminScaffold(stringResource(R.string.admin_settings), onBack, snackbar) { padding ->
        when (val s = state) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(s.error, vm::load, Modifier.padding(padding))
            is Loadable.Ready -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingToggles(s.value, vm::update)
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SourceEditor(s.value, vm::setSources)
            }
        }
    }
}

@Composable
private fun SettingToggles(state: AdminSettingsState, onChange: (DormitorySettingsInput) -> Unit) {
    val settings = state.settings
    val enabled = !state.busy
    ToggleRow(R.string.admin_set_comments, settings.commentsEnabled, enabled) { onChange(DormitorySettingsInput(commentsEnabled = it)) }
    ToggleRow(R.string.admin_set_photos, settings.photosEnabled, enabled) { onChange(DormitorySettingsInput(photosEnabled = it)) }
    ToggleRow(R.string.admin_set_uploads, settings.userPhotoUploadsEnabled, enabled) {
        onChange(DormitorySettingsInput(userPhotoUploadsEnabled = it))
    }
    ToggleRow(R.string.admin_set_stock, settings.stockPhotosEnabled, enabled) { onChange(DormitorySettingsInput(stockPhotosEnabled = it)) }
}

@Composable
private fun ToggleRow(@StringRes label: Int, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** The internet photo sources: a checkbox each and up and down buttons that set the order of the used ones. */
@Composable
private fun SourceEditor(state: AdminSettingsState, onSave: (List<StockPhotoSource>) -> Unit) {
    val used = state.settings.stockPhotoSources.toList()
    val rows = sourceRows(used, state.available)
    val order = rows.filter { it.enabled }.map { it.source }
    Text(stringResource(R.string.admin_sources), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(R.string.admin_sources_hint),
        color = LocalKoliKajaColors.current.textMuted,
        style = MaterialTheme.typography.bodySmall
    )
    rows.forEach { row ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).toggleable(
                    value = row.enabled,
                    enabled = !state.busy,
                    role = Role.Checkbox,
                    onValueChange = { onSave(toggleSource(order, row.source, it)) }
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = row.enabled, onCheckedChange = null)
                Text(row.source.displayName(), modifier = Modifier.padding(start = 12.dp))
            }
            if (row.enabled) {
                val canUp = !state.busy && order.firstOrNull() != row.source
                val canDown = !state.busy && order.lastOrNull() != row.source
                TextButton(onClick = { onSave(moveSource(order, row.source, -1)) }, enabled = canUp) { Text("▲") }
                TextButton(onClick = { onSave(moveSource(order, row.source, 1)) }, enabled = canDown) { Text("▼") }
            }
        }
    }
}
