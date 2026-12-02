// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.core.auth.DormitoryRef
import io.github.madarlevi.kolikaja.core.report.ReportHost
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.report.rememberReportState
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.MealCard
import io.github.madarlevi.kolikaja.core.ui.appSavedViewModel
import io.github.madarlevi.kolikaja.core.ui.label
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.ratingLabels
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private const val SWIPE_DISTANCE = 120f

/** What the menu screen can open besides a meal. */
data class MenuNavigation(val onOpenMeal: (UUID) -> Unit, val onSettings: () -> Unit, val onMealPreferences: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(dormitory: DormitoryRef, timezone: String?, navigation: MenuNavigation) {
    val dormitoryId = UUID.fromString(dormitory.id)
    val vm = appSavedViewModel(key = "menu-${dormitory.id}") { container, saved -> MenuViewModel(container, dormitoryId, saved) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val report = rememberReportState()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now(zone(timezone))
    LaunchedEffect(vm) {
        // Back from the settings screen: the hidden meal periods may have changed.
        vm.loadPreferences()
        vm.events.collect { event ->
            when (event) {
                is MenuEvent.Saved -> {
                    val label = context.getString(ratingLabels[event.value - 1])
                    val result = snackbar.showSnackbar(
                        message = context.getString(R.string.rating_saved, label),
                        actionLabel = context.getString(R.string.action_undo)
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.undo(event.mealId, event.previous)
                }
                MenuEvent.Removed -> snackbar.showSnackbar(context.getString(R.string.rating_removed))
                is MenuEvent.Failed -> snackbar.showSnackbar(context.getString(event.error.messageRes()))
            }
        }
    }
    Scaffold(
        topBar = { MenuTopBar(dormitory.name, state.selected, { picking = true }, navigation.onSettings) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            WeekStrip(state.selected, today, vm::select)
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                DayArea(state, today, vm, navigation, report::open)
            }
        }
    }
    if (picking) {
        DatePickerHost(state.selected, onDismiss = { picking = false }, onPick = {
            picking = false
            vm.select(it)
        })
    }
    ReportHost(report, dormitoryId, snackbar)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuTopBar(dormitoryName: String, selected: LocalDate, onPickDate: () -> Unit, onSettings: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    TopAppBar(
        title = {
            Column {
                Text(selected.format(format), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(
                    dormitoryName.ifBlank { stringResource(R.string.app_name) },
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalKoliKajaColors.current.textMuted,
                    maxLines = 1
                )
            }
        },
        actions = {
            TextButton(onClick = onPickDate) { Text("📅  " + stringResource(R.string.menu_pick_date)) }
            TextButton(onClick = onSettings) { Text(stringResource(R.string.menu_settings)) }
        }
    )
}

/** The content of the selected day; swiping left or right moves to the next or previous day. */
@Composable
private fun DayArea(
    state: MenuUiState,
    today: LocalDate,
    vm: MenuViewModel,
    navigation: MenuNavigation,
    onReport: (ReportTarget) -> Unit
) {
    val selected by rememberUpdatedState(state.selected)
    Column(
        Modifier.fillMaxSize().pointerInput(Unit) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    if (total <= -SWIPE_DISTANCE) vm.select(selected.plusDays(1))
                    if (total >= SWIPE_DISTANCE) vm.select(selected.minusDays(1))
                },
                onHorizontalDrag = { _, amount -> total += amount }
            )
        }
    ) {
        when (val menus = state.menus) {
            Loadable.Loading -> LoadingState()
            is Loadable.Failed -> ErrorState(menus.error, vm::retry)
            is Loadable.Ready -> {
                val day = dayContent(menus.value, state.selected, state.hidden)
                DayList(day, today, state.pending, vm, navigation, onReport)
            }
        }
    }
}

@Composable
private fun DayList(
    day: DayContent,
    today: LocalDate,
    pending: Map<UUID, Int?>,
    vm: MenuViewModel,
    navigation: MenuNavigation,
    onReport: (ReportTarget) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (day.hiddenCount > 0) {
            item(key = "hidden") {
                AssistChip(
                    onClick = navigation.onMealPreferences,
                    label = { Text(pluralStringResource(R.plurals.menu_hidden_periods, day.hiddenCount, day.hiddenCount)) }
                )
            }
        }
        if (day.sections.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.menu_empty_day_long),
                    color = LocalKoliKajaColors.current.textMuted,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            }
        }
        sectionItems(day, today, pending, vm, navigation.onOpenMeal, onReport)
    }
}

private fun LazyListScope.sectionItems(
    day: DayContent,
    today: LocalDate,
    pending: Map<UUID, Int?>,
    vm: MenuViewModel,
    onOpenMeal: (UUID) -> Unit,
    onReport: (ReportTarget) -> Unit
) {
    day.sections.forEach { section ->
        item(key = "period-${section.period}") {
            Text(
                stringResource(section.period.label()),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        section.menus.forEach { menu ->
            menu.title?.let { title ->
                item(key = "title-${menu.id}") {
                    Text(title, style = MaterialTheme.typography.labelLarge, color = LocalKoliKajaColors.current.textMuted)
                }
            }
            items(menu.meals, key = { "meal-${it.id}" }) { meal ->
                MealCard(
                    meal = meal,
                    myRating = if (pending.containsKey(meal.id)) pending[meal.id] else meal.myRating,
                    ratingEnabled = !menu.menuDate.isAfter(today),
                    onRate = { vm.rate(meal, it) },
                    onOpen = { onOpenMeal(meal.id) },
                    onReport = onReport
                )
            }
        }
    }
}

private fun zone(id: String?): ZoneId = id?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
