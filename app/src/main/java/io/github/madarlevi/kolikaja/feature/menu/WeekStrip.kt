// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

/** The seven days of the selected week with an arrow on each side that moves one week. */
@Composable
fun WeekStrip(selected: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val fullFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val previousWeek = stringResource(R.string.menu_previous_week)
    val nextWeek = stringResource(R.string.menu_next_week)
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = { onSelect(shiftWeeks(selected, -1)) },
            modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 48.dp).semantics { contentDescription = previousWeek }
        ) { Text("‹", style = MaterialTheme.typography.titleLarge) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (day in weekDays(selected)) {
                DayCell(
                    day = day,
                    label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    description = day.format(fullFormat),
                    state = DayCellState(selected = day == selected, today = day == today),
                    onClick = { onSelect(day) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        TextButton(
            onClick = { onSelect(shiftWeeks(selected, 1)) },
            modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 48.dp).semantics { contentDescription = nextWeek }
        ) { Text("›", style = MaterialTheme.typography.titleLarge) }
    }
}

private data class DayCellState(val selected: Boolean, val today: Boolean)

@Composable
private fun DayCell(
    day: LocalDate,
    label: String,
    description: String,
    state: DayCellState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val background = if (state.selected) colors.primary else Color.Transparent
    val textColor = if (state.selected) colors.onPrimary else colors.onBackground
    val border = if (state.today && !state.selected) Modifier.border(2.dp, colors.primary, shape) else Modifier
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(background)
            .then(border)
            .selectable(selected = state.selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = textColor, maxLines = 1)
            Text(
                day.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (state.today) FontWeight.Bold else FontWeight.Normal,
                color = if (state.today && !state.selected) colors.primary else textColor
            )
        }
    }
}

/** Material 3 date picker (year, month and day) for jumping to any date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerHost(selected: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = selected.toPickerMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(dateFromPickerMillis(it)) } ?: onDismiss() }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    ) {
        DatePicker(state = state)
    }
}
