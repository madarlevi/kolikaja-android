// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors

/** The frame of an admin screen: top bar with a back button and a snackbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScaffold(title: String, onBack: () -> Unit, snackbar: SnackbarHostState, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        content = content
    )
}

/**
 * An admin list: loading, error with retry, empty text and "load more". [header] is shown above the items;
 * [row] draws one entry and receives whether an action is running (to disable its buttons).
 */
@Composable
fun <T> PagedScreen(
    title: String,
    onBack: () -> Unit,
    vm: PagedViewModel<T>,
    emptyText: String,
    header: @Composable () -> Unit = {},
    row: @Composable (T, Boolean) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm) { vm.errorEvents.collect { snackbar.showSnackbar(context.getString(it.messageRes())) } }
    AdminScaffold(title, onBack, snackbar) { padding ->
        when (val loaded = state.items) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(loaded.error, vm::reload, Modifier.padding(padding))
            is Loadable.Ready -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { header() }
                if (loaded.value.isEmpty()) item { Text(emptyText, color = LocalKoliKajaColors.current.textMuted) }
                items(loaded.value) { row(it, state.busy) }
                if (state.next != null) {
                    item { TextButton(onClick = vm::more, enabled = !state.busy) { Text(stringResource(R.string.admin_load_more)) } }
                }
            }
        }
    }
}
