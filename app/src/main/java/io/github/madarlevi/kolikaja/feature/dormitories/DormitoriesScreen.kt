// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.dormitories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.DormitorySummary
import io.github.madarlevi.kolikaja.api.models.Membership
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.auth.DormitoryRef
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DormitoriesUiState(
    val mine: Loadable<List<Membership>> = Loadable.Loading,
    val query: String = "",
    val results: Loadable<List<DormitorySummary>> = Loadable.Loading,
    val joining: String? = null
)

class DormitoriesViewModel(private val container: AppContainer) : ViewModel() {
    private val mutableState = MutableStateFlow(DormitoriesUiState())
    val state: StateFlow<DormitoriesUiState> = mutableState.asStateFlow()
    private val messageChannel = Channel<ApiError>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    init {
        reload()
    }

    fun reload() {
        mutableState.update { it.copy(mine = Loadable.Loading) }
        viewModelScope.launch {
            val result = apiCall { container.api().me.listMyDormitories() }
            mutableState.update {
                it.copy(
                    mine = when (result) {
                        is ApiResult.Ok -> Loadable.Ready(result.value.`data`)
                        is ApiResult.Err -> Loadable.Failed(result.error)
                    }
                )
            }
        }
        search()
    }

    fun onQuery(v: String) = mutableState.update { it.copy(query = v) }

    fun search() {
        val q = state.value.query.trim().ifBlank { null }
        mutableState.update { it.copy(results = Loadable.Loading) }
        viewModelScope.launch {
            val result = apiCall { container.api().dormitories.searchDormitories(q = q, limit = SEARCH_LIMIT) }
            mutableState.update {
                it.copy(
                    results = when (result) {
                        is ApiResult.Ok -> Loadable.Ready(result.value.`data`)
                        is ApiResult.Err -> Loadable.Failed(result.error)
                    }
                )
            }
        }
    }

    fun select(id: String, name: String) {
        viewModelScope.launch { container.sessionManager.selectDormitory(DormitoryRef(id, name)) }
    }

    fun join(dormitory: DormitorySummary) {
        mutableState.update { it.copy(joining = dormitory.id.toString()) }
        viewModelScope.launch {
            when (val result = apiCall { container.api().members.joinDormitory(dormitory.id) }) {
                is ApiResult.Ok -> container.sessionManager.selectDormitory(DormitoryRef(dormitory.id.toString(), dormitory.name))
                is ApiResult.Err -> messageChannel.send(result.error)
            }
            mutableState.update { it.copy(joining = null) }
        }
    }

    private companion object {
        const val SEARCH_LIMIT = 50
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DormitoriesScreen(scopeKey: String, onBack: (() -> Unit)? = null) {
    // One instance per server and user, so nobody sees the previous user's list.
    val vm = appViewModel(key = "dormitories-$scopeKey") { DormitoriesViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm) {
        vm.messages.collect { snackbar.showSnackbar(context.getString(it.messageRes())) }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dormitories_title)) },
                navigationIcon = {
                    if (onBack != null) TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (val mine = state.mine) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(mine.error, vm::reload, Modifier.padding(padding))
            is Loadable.Ready -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { SectionTitle(stringResource(R.string.dormitories_mine)) }
                if (mine.value.isEmpty()) {
                    item { Text(stringResource(R.string.dormitories_none), color = LocalKoliKajaColors.current.textMuted) }
                }
                items(mine.value, key = { "m-" + it.dormitory.id }) { m ->
                    DormitoryCard(m.dormitory, onClick = { vm.select(m.dormitory.id.toString(), m.dormitory.name) })
                }
                item {
                    Column {
                        SectionTitle(stringResource(R.string.dormitories_search_label))
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = vm::onQuery,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                when (val results = state.results) {
                    Loadable.Loading -> item { LoadingState(Modifier.padding(24.dp)) }
                    is Loadable.Failed -> item { Text(stringResource(results.error.messageRes()), color = MaterialTheme.colorScheme.error) }
                    is Loadable.Ready -> {
                        val others = results.value.filter { !it.isMember }
                        if (others.isEmpty()) {
                            item { Text(stringResource(R.string.dormitories_search_empty), color = LocalKoliKajaColors.current.textMuted) }
                        }
                        items(others, key = { "s-" + it.id }) { d ->
                            DormitoryCard(d, onClick = null) {
                                if (d.joinPolicy == DormitorySummary.JoinPolicy.OPEN) {
                                    Button(onClick = { vm.join(d) }, enabled = state.joining == null) {
                                        Text(stringResource(R.string.dormitories_join))
                                    }
                                } else {
                                    Text(stringResource(R.string.dormitories_invite_only), color = LocalKoliKajaColors.current.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
private fun DormitoryCard(d: DormitorySummary, onClick: (() -> Unit)?, action: @Composable () -> Unit = {}) {
    val base = Modifier.fillMaxWidth()
    Card(if (onClick != null) base.clickable(onClick = onClick) else base) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleMedium)
                val line = listOfNotNull(d.city, stringResource(R.string.dormitories_members_count, d.memberCount)).joinToString(" · ")
                Text(line, color = LocalKoliKajaColors.current.textMuted, style = MaterialTheme.typography.bodySmall)
                d.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2) }
            }
            action()
        }
    }
}
