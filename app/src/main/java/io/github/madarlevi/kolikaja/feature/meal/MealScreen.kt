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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.MealStats
import io.github.madarlevi.kolikaja.api.models.RecommendationValue
import io.github.madarlevi.kolikaja.core.report.ReportHost
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.report.rememberReportState
import io.github.madarlevi.kolikaja.core.ui.ErrorState
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.MealPhoto
import io.github.madarlevi.kolikaja.core.ui.RatingControl
import io.github.madarlevi.kolikaja.core.ui.allergenLine
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.choosePhoto
import io.github.madarlevi.kolikaja.core.ui.formatAverage
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.statsLine
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealScreen(dormitoryId: String, mealId: String, isStaff: Boolean, onBack: () -> Unit) {
    val vm = appViewModel(key = "meal-$mealId") { MealViewModel(it, UUID.fromString(dormitoryId), UUID.fromString(mealId)) }
    val comments = appViewModel(key = "comments-$mealId") { CommentsViewModel(it, UUID.fromString(dormitoryId), UUID.fromString(mealId)) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report = rememberReportState()
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val message = when (event) {
                is MealEvent.Failed -> event.error.messageRes()
                MealEvent.PhotoUploaded -> R.string.photo_uploaded
                MealEvent.PhotoUnreadable -> R.string.photo_unreadable
            }
            snackbar.showSnackbar(context.getString(message))
        }
    }
    LaunchedEffect(comments) {
        comments.errorEvents.collect { snackbar.showSnackbar(context.getString(commentErrorRes(it))) }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.meal_title)) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } },
                actions = {
                    if (isStaff && state is Loadable.Ready) {
                        TextButton(onClick = { picking = true }) { Text(stringResource(R.string.cover_open)) }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (val s = state) {
            Loadable.Loading -> LoadingState(Modifier.padding(padding))
            is Loadable.Failed -> ErrorState(s.error, vm::load, Modifier.padding(padding))
            is Loadable.Ready -> {
                MealContent(s.value, MealViewModels(vm, comments), report::open, Modifier.padding(padding)) {
                    scope.launch { snackbar.showSnackbar(context.getString(R.string.photo_no_camera)) }
                }
            }
        }
    }
    ReportHost(report, UUID.fromString(dormitoryId), snackbar)
    val loaded = (state as? Loadable.Ready)?.value
    if (picking && loaded != null) {
        CoverPickerSheet(dormitoryId, loaded, snackbar, onClose = { picking = false }, onChanged = vm::load)
    }
}

/** The ViewModels the meal content talks to. */
private data class MealViewModels(val meal: MealViewModel, val comments: CommentsViewModel)

@Composable
private fun MealContent(
    meal: MealDetail,
    models: MealViewModels,
    onReport: (ReportTarget) -> Unit,
    modifier: Modifier,
    onNoCamera: () -> Unit
) {
    val vm = models.meal
    val serverUrl = appContainer().sessionManager.state.value.serverUrl
    val muted = LocalKoliKajaColors.current.textMuted
    val gallery by vm.gallery.collectAsStateWithLifecycle()
    val upload by vm.upload.collectAsStateWithLifecycle()
    val voting by vm.voting.collectAsStateWithLifecycle()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val choice = choosePhoto(meal.coverMode, meal.coverPhoto, meal.stockPhoto, serverUrl)
        MealPhoto(meal.name, meal.id, choice, onReport, Modifier.clip(RoundedCornerShape(12.dp)))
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
        if (meal.ratingOpen) PhotoUploadSection(upload, vm::uploadPhoto, onNoCamera)
        PhotoGallery(gallery, vm.currentUserId, voting, vm::vote, onReport, vm::loadMorePhotos, vm::loadPhotos)
        CommentsSection(models.comments, onReport)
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
