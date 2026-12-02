// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.Allergen
import io.github.madarlevi.kolikaja.api.models.MealStats
import io.github.madarlevi.kolikaja.api.models.MealSummary
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors

/** "4,3 · 12 értékelés", "2 értékelés" (average hidden below 3) or "Még nincs értékelés". */
@Composable
fun statsLine(stats: MealStats): String {
    val locale = LocalConfiguration.current.locales[0]
    val average = stats.ratingAverage
    return when {
        stats.ratingCount == 0 -> stringResource(R.string.stats_no_ratings)
        average == null -> pluralStringResource(R.plurals.stats_count_only, stats.ratingCount, stats.ratingCount)
        else -> pluralStringResource(R.plurals.stats_rating_count, stats.ratingCount, formatAverage(average, locale), stats.ratingCount)
    }
}

@Composable
fun allergenLine(allergens: List<Allergen>?): String? {
    if (allergens.isNullOrEmpty()) return null
    val names = allergens.map { stringResource(it.label()) }
    return stringResource(R.string.allergens_line, names.joinToString(", "))
}

/** Meal "poster" card: photo (if any), category, name, allergens, community stats and the one-tap rating row. */
@Composable
fun MealCard(
    meal: MealSummary,
    myRating: Int?,
    ratingEnabled: Boolean,
    onRate: (Int) -> Unit,
    onOpen: () -> Unit,
    onReport: (ReportTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val muted = LocalKoliKajaColors.current.textMuted
    val serverUrl = appContainer().sessionManager.state.value.serverUrl
    Card(modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        MealPhoto(meal.name, meal.id, choosePhoto(meal.coverMode, meal.coverPhoto, meal.stockPhoto, serverUrl), onReport, compact = true)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            meal.category?.let { Text(it.name.uppercase(), color = muted, style = MaterialTheme.typography.labelSmall) }
            Text(meal.name, style = MaterialTheme.typography.titleMedium)
            allergenLine(meal.allergens)?.let { Text(it, color = muted, style = MaterialTheme.typography.bodySmall) }
            Text(statsLine(meal.stats), color = muted, style = MaterialTheme.typography.bodySmall)
            RatingControl(selected = myRating, enabled = ratingEnabled, onSelect = onRate, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
