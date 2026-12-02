// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import io.github.madarlevi.kolikaja.api.models.MealCoverMode
import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.api.models.MealStats
import io.github.madarlevi.kolikaja.api.models.MealSummary
import io.github.madarlevi.kolikaja.api.models.Menu
import io.github.madarlevi.kolikaja.api.models.MenuStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

class MenuLogicTest {
    private val day = LocalDate.of(2026, 12, 2)
    private val stats = MealStats(0, null, listOf(0, 0, 0, 0, 0), 0, null, 0, 0)

    private fun meal(name: String, position: Int) = MealSummary(
        id = UUID.randomUUID(),
        menuId = UUID.randomUUID(),
        category = null,
        name = name,
        description = null,
        allergens = null,
        allergenNote = null,
        position = position,
        stats = stats,
        myRating = null,
        myRecommendation = null,
        commentCount = 0,
        photoCount = 0,
        coverPhoto = null,
        coverMode = MealCoverMode.AUTO,
        stockPhoto = null
    )

    private fun menu(date: LocalDate, period: MealPeriod, vararg meals: MealSummary) = Menu(
        id = UUID.randomUUID(),
        dormitoryId = UUID.randomUUID(),
        menuDate = date,
        mealPeriod = period,
        title = null,
        note = null,
        status = MenuStatus.PUBLISHED,
        publishedAt = null,
        meals = meals.toList(),
        createdAt = OffsetDateTime.now(),
        updatedAt = OffsetDateTime.now()
    )

    @Test
    fun weekStartsOnMonday() {
        assertEquals(LocalDate.of(2026, 11, 30), weekStart(day))
        assertEquals(DayOfWeek.MONDAY, weekStart(day).dayOfWeek)
        // A Monday is its own week start, a Sunday belongs to the week that began six days earlier.
        assertEquals(LocalDate.of(2026, 11, 30), weekStart(LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 11, 30), weekStart(LocalDate.of(2026, 12, 6)))
        assertEquals(LocalDate.of(2026, 12, 7), weekStart(LocalDate.of(2026, 12, 7)))
    }

    @Test
    fun weekHasSevenConsecutiveDaysFromMondayToSunday() {
        val days = weekDays(day)
        assertEquals(7, days.size)
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, days.last().dayOfWeek)
        assertTrue(days.contains(day))
        assertEquals(days, weekDays(days.last()))
    }

    @Test
    fun arrowsMoveOneWeekAndKeepTheWeekday() {
        assertEquals(LocalDate.of(2026, 12, 9), shiftWeeks(day, 1))
        assertEquals(LocalDate.of(2026, 11, 25), shiftWeeks(day, -1))
        assertEquals(day, shiftWeeks(shiftWeeks(day, 1), -1))
        assertEquals(DayOfWeek.WEDNESDAY, shiftWeeks(day, 5).dayOfWeek)
    }

    @Test
    fun weekCrossesTheYearBoundary() {
        // 2026-12-31 is a Thursday; its week runs from 2026-12-28 to 2027-01-03.
        val days = weekDays(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2026, 12, 28), days.first())
        assertEquals(LocalDate.of(2027, 1, 3), days.last())
        assertEquals(LocalDate.of(2027, 1, 7), shiftWeeks(LocalDate.of(2026, 12, 31), 1))
        assertEquals(LocalDate.of(2026, 12, 28), weekStart(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun weekContainsTheLeapDay() {
        // 2028-02-29 is a Tuesday.
        val days = weekDays(LocalDate.of(2028, 2, 29))
        assertEquals(LocalDate.of(2028, 2, 28), days.first())
        assertEquals(LocalDate.of(2028, 3, 5), days.last())
        assertTrue(days.contains(LocalDate.of(2028, 2, 29)))
        assertEquals(LocalDate.of(2028, 2, 29), shiftWeeks(LocalDate.of(2028, 2, 22), 1))
        assertEquals(LocalDate.of(2028, 3, 1), LocalDate.of(2028, 2, 29).plusDays(1))
    }

    @Test
    fun pickerMillisRoundTrip() {
        for (date in listOf(day, LocalDate.of(2028, 2, 29), LocalDate.of(2025, 1, 1), LocalDate.of(1999, 12, 31))) {
            assertEquals(date, dateFromPickerMillis(date.toPickerMillis()))
        }
        assertEquals(0L, LocalDate.of(1970, 1, 1).toPickerMillis())
    }

    @Test
    fun dayGroupsMealsByPeriodInDayOrder() {
        val menus = listOf(
            menu(day, MealPeriod.DINNER, meal("Soup", 0)),
            menu(day, MealPeriod.ALL_DAY, meal("Fruit", 0)),
            menu(day, MealPeriod.BREAKFAST, meal("Roll", 0)),
            menu(day, MealPeriod.LUNCH, meal("Stew", 0))
        )
        val content = dayContent(menus, day, emptySet())
        assertEquals(
            listOf(MealPeriod.BREAKFAST, MealPeriod.LUNCH, MealPeriod.DINNER, MealPeriod.ALL_DAY),
            content.sections.map { it.period }
        )
        assertEquals(0, content.hiddenCount)
    }

    @Test
    fun mealsAreSortedByPositionAndOtherDaysAreIgnored() {
        val menus = listOf(
            menu(day, MealPeriod.LUNCH, meal("C", 2), meal("A", 0), meal("B", 1)),
            menu(day.plusDays(1), MealPeriod.LUNCH, meal("Tomorrow", 0))
        )
        val content = dayContent(menus, day, emptySet())
        assertEquals(1, content.sections.size)
        assertEquals(listOf("A", "B", "C"), content.sections.single().menus.single().meals.map { it.name })
    }

    @Test
    fun menusWithoutMealsAreLeftOut() {
        val content = dayContent(listOf(menu(day, MealPeriod.LUNCH)), day, emptySet())
        assertTrue(content.sections.isEmpty())
        assertEquals(0, content.hiddenCount)
    }

    @Test
    fun hiddenPeriodsAreRemovedAndCounted() {
        val menus = listOf(
            menu(day, MealPeriod.BREAKFAST, meal("Roll", 0)),
            menu(day, MealPeriod.LUNCH, meal("Stew", 0)),
            menu(day, MealPeriod.DINNER, meal("Soup", 0)),
            menu(day.plusDays(1), MealPeriod.BREAKFAST, meal("Other day", 0))
        )
        val content = dayContent(menus, day, setOf(MealPeriod.BREAKFAST, MealPeriod.LUNCH))
        assertEquals(listOf(MealPeriod.DINNER), content.sections.map { it.period })
        assertEquals(2, content.hiddenCount)
    }

    @Test
    fun everythingHiddenLeavesNoSections() {
        val menus = listOf(menu(day, MealPeriod.DINNER, meal("Soup", 0)))
        val content = dayContent(menus, day, MealPeriod.entries.toSet())
        assertTrue(content.sections.isEmpty())
        assertEquals(1, content.hiddenCount)
    }

    @Test
    fun periodVisibilityToggles() {
        val hidden = setOf(MealPeriod.BREAKFAST)
        assertEquals(setOf(MealPeriod.BREAKFAST, MealPeriod.LUNCH), withPeriodVisible(hidden, MealPeriod.LUNCH, visible = false))
        assertEquals(emptySet<MealPeriod>(), withPeriodVisible(hidden, MealPeriod.BREAKFAST, visible = true))
        assertEquals(hidden, withPeriodVisible(hidden, MealPeriod.DINNER, visible = true))
    }
}
