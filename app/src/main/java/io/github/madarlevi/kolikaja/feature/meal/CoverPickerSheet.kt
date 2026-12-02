// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.MealDetail
import io.github.madarlevi.kolikaja.api.models.Photo
import io.github.madarlevi.kolikaja.api.models.StockPhotoCandidate
import io.github.madarlevi.kolikaja.core.ui.Loadable
import io.github.madarlevi.kolikaja.core.ui.StockPhotoView
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.appViewModel
import io.github.madarlevi.kolikaja.core.ui.creditText
import io.github.madarlevi.kolikaja.core.ui.displayName
import io.github.madarlevi.kolikaja.core.ui.messageRes
import io.github.madarlevi.kolikaja.core.ui.resolvePhotoUrl
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors
import io.github.madarlevi.kolikaja.core.ui.toView
import java.util.UUID

/**
 * "Choose photo" for moderators and administrators: automatic, no photo, search words, and two tabs, the
 * meal's user photos and internet photos (search by source, preview, choose). [onChanged] reloads the meal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverPickerSheet(dormitoryId: String, meal: MealDetail, snackbar: SnackbarHostState, onClose: () -> Unit, onChanged: () -> Unit) {
    val target = PickerTarget(UUID.fromString(dormitoryId), meal.id, meal.name)
    val vm = appViewModel(key = "cover-${meal.id}") { CoverPickerViewModel(it, target) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                PickerEvent.Changed -> {
                    onChanged()
                    onClose()
                }
                is PickerEvent.Failed -> snackbar.showSnackbar(context.getString(event.error.messageRes()))
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onClose) {
        var tab by rememberSaveable { mutableIntStateOf(0) }
        LazyColumn(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(stringResource(R.string.cover_title), style = MaterialTheme.typography.titleLarge) }
            item { QuickChoices(state.busy, vm) }
            item { SearchWords(state.busy, vm::saveSearchWords) }
            item {
                PrimaryTabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.cover_tab_user)) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.cover_tab_internet)) })
                }
            }
            if (tab == 0) userPhotoItems(state, vm) else internetItems(state, meal, vm)
        }
    }
}

@Composable
private fun QuickChoices(busy: Boolean, vm: CoverPickerViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = vm::useAutomatic, enabled = !busy) { Text(stringResource(R.string.cover_automatic)) }
        OutlinedButton(onClick = vm::useNoPhoto, enabled = !busy) { Text(stringResource(R.string.cover_none)) }
    }
}

@Composable
private fun SearchWords(busy: Boolean, onSave: (String) -> Unit) {
    var words by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = words,
            onValueChange = { words = it.take(SEARCH_MAX) },
            label = { Text(stringResource(R.string.cover_search_words)) },
            supportingText = { Text(stringResource(R.string.cover_search_words_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = { onSave(words) }, enabled = !busy) { Text(stringResource(R.string.cover_search_words_save)) }
    }
}

private fun LazyListScope.userPhotoItems(state: PickerState, vm: CoverPickerViewModel) {
    when (val photos = state.photos) {
        Loadable.Loading -> item { Text(stringResource(R.string.loading)) }
        is Loadable.Failed -> item { OutlinedButton(onClick = vm::loadPhotos) { Text(stringResource(R.string.action_retry)) } }
        is Loadable.Ready -> {
            if (photos.value.isEmpty()) item { Text(stringResource(R.string.photos_empty), color = LocalKoliKajaColors.current.textMuted) }
            items(photos.value, key = { it.id }) { photo -> UserPhotoRow(photo, state.busy) { vm.useUserPhoto(photo) } }
        }
    }
}

@Composable
private fun UserPhotoRow(photo: Photo, busy: Boolean, onUse: () -> Unit) {
    val container = appContainer()
    val url = photo.urls?.let { resolvePhotoUrl(container.sessionManager.state.value.serverUrl, it.thumb) }
    val author = photo.author.displayName ?: stringResource(R.string.photo_author_deleted)
    PickerRow(
        image = { if (url != null) Thumb(url, container.photoImageLoader, author) },
        text = AnnotatedString(stringResource(R.string.photo_by, author)),
        busy = busy,
        onUse = onUse
    )
}

private fun LazyListScope.internetItems(state: PickerState, meal: MealDetail, vm: CoverPickerViewModel) {
    val source = state.source
    if (state.sources.isEmpty() || source == null) {
        item { Text(stringResource(R.string.cover_internet_off), color = LocalKoliKajaColors.current.textMuted) }
        return
    }
    item { SearchBar(state, meal.name, vm) }
    when (val results = state.results) {
        null -> Unit
        Loadable.Loading -> item { Text(stringResource(R.string.loading)) }
        is Loadable.Failed -> item {
            // 429: the source's hourly search allowance is used up; another source still works (kolikaja T-76).
            val text = if (results.error.status == HTTP_TOO_MANY_REQUESTS) {
                stringResource(R.string.cover_source_budget, source.displayName())
            } else {
                stringResource(results.error.messageRes())
            }
            Text(text, color = MaterialTheme.colorScheme.error)
        }
        is Loadable.Ready -> {
            if (results.value.isEmpty()) item { Text(stringResource(R.string.cover_no_results)) }
            items(results.value, key = { "${it.source}-${it.sourceId}" }) { candidate ->
                CandidateRow(candidate, state.busy) { vm.useStockPhoto(candidate, meal.coverMode) }
            }
        }
    }
}

@Composable
private fun SearchBar(state: PickerState, dishName: String, vm: CoverPickerViewModel) {
    var query by rememberSaveable { mutableStateOf(dishName) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (source in state.sources) {
                FilterChip(
                    selected = source == state.source,
                    onClick = { vm.selectSource(source) },
                    label = { Text(source.displayName()) }
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(SEARCH_MAX) },
            label = { Text(stringResource(R.string.cover_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { vm.search(query) }, enabled = query.isNotBlank()) { Text(stringResource(R.string.cover_search_button)) }
    }
}

@Composable
private fun CandidateRow(candidate: StockPhotoCandidate, busy: Boolean, onUse: () -> Unit) {
    val container = appContainer()
    // Candidates that fail the URL guards are not offered at all.
    val view: StockPhotoView = candidate.toView(container.sessionManager.state.value.serverUrl) ?: return
    val loader = if (view.viaServer) container.photoImageLoader else container.stockImageLoader
    PickerRow(
        image = { Thumb(view.thumbUrl, loader, view.credit.authorName) },
        text = creditText(view.credit),
        busy = busy,
        onUse = onUse
    )
}

@Composable
private fun PickerRow(image: @Composable () -> Unit, text: AnnotatedString, busy: Boolean, onUse: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        image()
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Button(onClick = onUse, enabled = !busy, modifier = Modifier.padding(start = 4.dp)) { Text(stringResource(R.string.cover_choose)) }
    }
}

@Composable
private fun Thumb(model: String, loader: ImageLoader, description: String) {
    AsyncImage(
        model = model,
        contentDescription = description,
        imageLoader = loader,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(width = 96.dp, height = 64.dp).clip(RoundedCornerShape(8.dp))
    )
}

private const val SEARCH_MAX = 200

private const val HTTP_TOO_MANY_REQUESTS = 429
