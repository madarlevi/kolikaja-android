// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.DayMenus
import io.github.madarlevi.kolikaja.api.models.Menu
import io.github.madarlevi.kolikaja.api.models.WeekMenus
import io.github.madarlevi.kolikaja.core.auth.DormitoryRef
import io.github.madarlevi.kolikaja.core.report.ReportHost
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.report.rememberReportState
import io.github.madarlevi.kolikaja.core.ui.EmptyState
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.MealCard
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.label
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.ratingLabels
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(dormitory: DormitoryRef, onOpenMeal: (UUID) -> Unit, onSettings: () -> Unit) {
    val dormitoryId = UUID.fromString(dormitory.id)
    val vm = appViewModel(key = "menu-${dormitory.id}") { MenuViewModel(it, dormitoryId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val report = rememberReportState()
    val context = LocalContext.current
    LaunchedEffect(vm) {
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
        topBar = {
            TopAppBar(
                title = { Text(dormitory.name.ifBlank { stringResource(R.string.app_name) }) },
                actions = { TextButton(onClick = onSettings) { Text(stringResource(R.string.menu_settings)) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = state.tab) {
                Tab(selected = state.tab == 0, onClick = { vm.selectTab(0) }, text = { Text(stringResource(R.string.menu_today)) })
                Tab(selected = state.tab == 1, onClick = { vm.selectTab(1) }, text = { Text(stringResource(R.string.menu_week)) })
            }
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = { vm.load(refresh = true) }, modifier = Modifier.fillMaxSize()) {
                if (state.tab == 0) {
                    TodayTab(state.today, state.pending, vm, onOpenMeal, report::open)
                } else {
                    WeekTab(state.week, state.pending, vm, onOpenMeal, report::open)
                }
            }
        }
    }
    ReportHost(report, dormitoryId, snackbar)
}

@Composable
private fun TodayTab(
    today: Loadable<DayMenus>,
    pending: Map<UUID, Int?>,
    vm: MenuViewModel,
    onOpenMeal: (UUID) -> Unit,
    onReport: (ReportTarget) -> Unit
) {
    when (today) {
        Loadable.Loading -> LoadingState()
        is Loadable.Failed -> ErrorState(today.error, { vm.load() })
        is Loadable.Ready -> {
            val day = today.value
            if (day.menus.isEmpty()) {
                EmptyState(stringResource(R.string.menu_empty_today))
            } else {
                val todayDate = LocalDate.now(zone(day.timezone))
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    menuItems(day.menus, todayDate, pending, vm, onOpenMeal, onReport)
                }
            }
        }
    }
}

@Composable
private fun WeekTab(
    week: Loadable<WeekMenus>,
    pending: Map<UUID, Int?>,
    vm: MenuViewModel,
    onOpenMeal: (UUID) -> Unit,
    onReport: (ReportTarget) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    when (week) {
        Loadable.Loading -> LoadingState()
        is Loadable.Failed -> ErrorState(week.error, { vm.load() })
        is Loadable.Ready -> {
            val todayDate = LocalDate.now(zone(week.value.timezone))
            val muted = LocalKoliKajaColors.current.textMuted
            val noMenu = stringResource(R.string.menu_empty_day)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                week.value.days.forEach { day ->
                    item(key = "day-${day.date}") {
                        val colors = MaterialTheme.colorScheme
                        Text(
                            day.date.format(dayFormat),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (day.date == todayDate) colors.primary else colors.onBackground,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    if (day.menus.isEmpty()) {
                        item(key = "empty-${day.date}") { Text(noMenu, color = muted) }
                    }
                    menuItems(day.menus, todayDate, pending, vm, onOpenMeal, onReport)
                }
            }
        }
    }
}

private fun LazyListScope.menuItems(
    menus: List<Menu>,
    today: LocalDate,
    pending: Map<UUID, Int?>,
    vm: MenuViewModel,
    onOpenMeal: (UUID) -> Unit,
    onReport: (ReportTarget) -> Unit
) {
    menus.forEach { menu ->
        item(key = "menu-${menu.id}") {
            val title = listOfNotNull(stringResource(menu.mealPeriod.label()), menu.title).joinToString(" · ")
            Text(title, style = MaterialTheme.typography.labelLarge, color = LocalKoliKajaColors.current.textMuted)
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

private fun zone(id: String): ZoneId = runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())
