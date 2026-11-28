// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.MealStats
import io.github.madarlevi.kolikaja.api.models.RatingRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationRequest
import io.github.madarlevi.kolikaja.api.models.RecommendationValue
import io.github.madarlevi.kolikaja.core.AppContainer
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.network.apiCall
import io.github.madarlevi.kolikaja.core.network.apiCallNoContent
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.RatingControl
import io.github.madarlevi.kolikaja.core.ui.allergenLine
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.formatAverage
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.statsLine
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

class MealViewModel(private val container: AppContainer, private val dormitoryId: UUID, private val mealId: UUID) : ViewModel() {
    private val mutableState = MutableStateFlow<Loadable<MealDetail>>(Loadable.Loading)
    val state: StateFlow<Loadable<MealDetail>> = mutableState.asStateFlow()
    private val errorChannel = Channel<ApiError>(Channel.BUFFERED)
    val errors = errorChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableState.value = when (val r = apiCall { container.api().meals.getMeal(dormitoryId, mealId) }) {
                is ApiResult.Ok -> Loadable.Ready(r.value)
                is ApiResult.Err -> Loadable.Failed(r.error)
            }
        }
    }

    fun rate(value: Int) = act { apiCall { container.api().meals.putMyRating(dormitoryId, mealId, RatingRequest(value)) } }

    fun deleteRating() = act { apiCallNoContent { container.api().meals.deleteMyRating(dormitoryId, mealId) } }

    /** Tapping the current recommendation again withdraws it. */
    fun recommend(value: RecommendationValue, current: RecommendationValue?) = act {
        if (value == current) {
            apiCallNoContent { container.api().meals.deleteMyRecommendation(dormitoryId, mealId) }
        } else {
            apiCall { container.api().meals.putMyRecommendation(dormitoryId, mealId, RecommendationRequest(value)) }
        }
    }

    private fun act(block: suspend () -> ApiResult<*>) {
        viewModelScope.launch {
            val result = block()
            if (result is ApiResult.Err) errorChannel.send(result.error)
            load()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealScreen(dormitoryId: String, mealId: String, onBack: () -> Unit) {
    val vm = appViewModel(key = "meal-$mealId") { MealViewModel(it, UUID.fromString(dormitoryId), UUID.fromString(mealId)) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm) { vm.errors.collect { snackbar.showSnackbar(context.getString(it.messageRes())) } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.meal_title)) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (val s = state) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(s.error, vm::load, Modifier.padding(padding))
            is Loadable.Ready -> MealContent(s.value, vm, Modifier.padding(padding))
        }
    }
}

@Composable
private fun MealContent(meal: MealDetail, vm: MealViewModel, modifier: Modifier) {
    val muted = LocalKoliKajaColors.current.textMuted
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        meal.category?.let { Text(it.name.uppercase(), color = muted, style = MaterialTheme.typography.labelMedium) }
        Text(meal.name, style = MaterialTheme.typography.headlineSmall)
        meal.description?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        val allergens = allergenLine(meal.allergens) ?: stringResource(R.string.meal_allergens_none_given)
        Text(allergens, style = MaterialTheme.typography.bodyMedium)
        meal.allergenNote?.let { Text(it, color = muted, style = MaterialTheme.typography.bodySmall) }
        Text(stringResource(R.string.meal_allergen_disclaimer), color = muted, style = MaterialTheme.typography.bodySmall)

        Text(
            stringResource(R.string.rating_control_label),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp)
        )
        RatingControl(selected = meal.myRating, enabled = meal.ratingOpen, onSelect = vm::rate)
        if (!meal.ratingOpen) {
            val notYet = meal.menu.menuDate.isAfter(LocalDate.now())
            Text(stringResource(if (notYet) R.string.rating_not_yet_open else R.string.rating_closed), color = muted)
        } else if (meal.myRating != null) {
            TextButton(onClick = vm::deleteRating) { Text(stringResource(R.string.rating_delete)) }
        }
        if (meal.ratingOpen || meal.myRecommendation != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = meal.myRecommendation == RecommendationValue.RECOMMENDED,
                    onClick = { vm.recommend(RecommendationValue.RECOMMENDED, meal.myRecommendation) },
                    enabled = meal.ratingOpen,
                    label = { Text(stringResource(R.string.meal_recommend)) }
                )
                FilterChip(
                    selected = meal.myRecommendation == RecommendationValue.NOT_RECOMMENDED,
                    onClick = { vm.recommend(RecommendationValue.NOT_RECOMMENDED, meal.myRecommendation) },
                    enabled = meal.ratingOpen,
                    label = { Text(stringResource(R.string.meal_not_recommend)) }
                )
            }
        }
        Statistics(meal.stats)
    }
}

/** Community statistics (DESIGN.md §4.3); individual ratings are never shown. */
@Composable
private fun Statistics(stats: MealStats) {
    val locale = LocalConfiguration.current.locales[0]
    val colors = LocalKoliKajaColors.current
    Text(
        stringResource(R.string.meal_distribution),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
    Text(statsLine(stats), color = colors.textMuted)
    if (stats.ratingAverage != null) {
        val max = stats.ratingDistribution.maxOrNull()?.coerceAtLeast(1) ?: 1
        for (value in 5 downTo 1) {
            val count = stats.ratingDistribution.getOrElse(value - 1) { 0 }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(value.toString(), modifier = Modifier.width(16.dp))
                val track = MaterialTheme.colorScheme.surfaceVariant
                Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(track)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat() / max).background(colors.ratings[value - 1]))
                }
                Text(count.toString(), modifier = Modifier.width(32.dp), color = colors.textMuted)
            }
        }
    }
    stats.trustedRatingAverage?.let {
        Text(stringResource(R.string.meal_trusted_average, formatAverage(it, locale)), color = colors.textMuted)
    }
    if (stats.recommendedCount + stats.notRecommendedCount > 0) {
        Text(stringResource(R.string.meal_recommendations, stats.recommendedCount, stats.notRecommendedCount), color = colors.textMuted)
    }
}
