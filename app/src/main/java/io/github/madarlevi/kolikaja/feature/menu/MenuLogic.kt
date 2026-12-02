// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.api.models.Menu
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

private const val DAYS_IN_WEEK = 7L

/** The Monday of the week that contains [date]. */
fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** The seven days (Monday to Sunday) of the week that contains [date]. */
fun weekDays(date: LocalDate): List<LocalDate> {
    val start = weekStart(date)
    return (0 until DAYS_IN_WEEK).map { start.plusDays(it) }
}

/** The same weekday [weeks] weeks later (negative: earlier); used by the week arrows and the swipe. */
fun shiftWeeks(date: LocalDate, weeks: Int): LocalDate = date.plusWeeks(weeks.toLong())

/** The Material date picker works with UTC midnight milliseconds. */
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun dateFromPickerMillis(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/** The order in which the meal periods of a day are shown. */
val periodOrder: List<MealPeriod> = listOf(MealPeriod.BREAKFAST, MealPeriod.LUNCH, MealPeriod.DINNER, MealPeriod.ALL_DAY)

/** All menus of one meal period of the day (usually one). */
data class PeriodSection(val period: MealPeriod, val menus: List<Menu>)

/** What one day shows: the sections of the visible periods and how many menus the hidden periods hold. */
data class DayContent(val sections: List<PeriodSection>, val hiddenCount: Int)

/**
 * The menus of [date] grouped by meal period (breakfast, lunch, dinner, all day), meals in their server
 * order, menus without meals left out. Menus of [hidden] periods are not listed but counted.
 */
fun dayContent(menus: List<Menu>, date: LocalDate, hidden: Set<MealPeriod>): DayContent {
    val ofDay = menus.filter { it.menuDate == date }
    val visible = ofDay.filter { it.mealPeriod !in hidden }
    val sections = periodOrder.mapNotNull { period ->
        val inPeriod = visible
            .filter { it.mealPeriod == period && it.meals.isNotEmpty() }
            .map { menu -> menu.copy(meals = menu.meals.sortedBy { it.position }) }
        if (inPeriod.isEmpty()) null else PeriodSection(period, inPeriod)
    }
    return DayContent(sections, ofDay.count { it.mealPeriod in hidden && it.meals.isNotEmpty() })
}

/** [hidden] with [period] shown or hidden. */
fun withPeriodVisible(hidden: Set<MealPeriod>, period: MealPeriod, visible: Boolean): Set<MealPeriod> =
    if (visible) hidden - period else hidden + period
