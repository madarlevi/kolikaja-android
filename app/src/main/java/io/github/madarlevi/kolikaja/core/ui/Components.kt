// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.ui.theme.LocalKoliKajaColors

/** Value that is loading, loaded or failed. */
sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>

    data class Ready<T>(val value: T) : Loadable<T>

    data class Failed(val error: ApiError) : Loadable<Nothing>
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorState(error: ApiError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(errorText(error), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            textAlign = TextAlign.Center,
            color = LocalKoliKajaColors.current.textMuted,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/** Error text with the request ID when the server sent one (users quote it in reports). */
@Composable
fun errorText(error: ApiError): String {
    val message = stringResource(error.messageRes())
    val requestId = error.requestId
    return if (requestId != null && error.status >= 500) {
        stringResource(R.string.error_with_request_id, message, requestId)
    } else {
        message
    }
}

/**
 * The 1–5 rating control (DESIGN.md §4.2): five segments of at least 48 dp, each with its
 * number and colour (colour is never the only signal) and its full label for screen readers;
 * one tap selects. The selected value's label is shown below the row.
 */
@Composable
fun RatingControl(
    selected: Int?,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    val colors = LocalKoliKajaColors.current.ratings
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (value in 1..5) {
                val isSelected = selected == value
                val color = colors[value - 1]
                val description = stringResource(R.string.rating_segment_description, value, stringResource(ratingLabels[value - 1]))
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) color else Color.Transparent)
                        .border(2.dp, if (enabled) color else color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { if (!isSelected) onSelect(value) }
                        )
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        value.toString(),
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.background else color.copy(alpha = if (enabled) 1f else 0.5f),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
        if (showLabel && selected != null) {
            Text(
                stringResource(ratingLabels[selected - 1]),
                modifier = Modifier.padding(top = 6.dp),
                color = colors[selected - 1],
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
