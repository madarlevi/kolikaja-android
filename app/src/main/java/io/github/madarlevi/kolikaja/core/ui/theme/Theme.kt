// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Extra tokens of madarlevi/kolikaja docs/DESIGN.md §5.1 that Material 3 has no slot for. */
@Immutable
data class KoliKajaColors(val textMuted: Color, val ratings: List<Color>)

private val darkTokens = KoliKajaColors(
    textMuted = Color(0xFFA3ACBA),
    ratings = listOf(Color(0xFFF47C7C), Color(0xFFF59E5B), Color(0xFFE8C547), Color(0xFF9BD36A), Color(0xFF4CC38A))
)

private val lightTokens = KoliKajaColors(
    textMuted = Color(0xFF525B69),
    ratings = listOf(Color(0xFFB3261E), Color(0xFFB4470F), Color(0xFF7A6000), Color(0xFF356E1B), Color(0xFF1B6E45))
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFFFF8A3D),
    onPrimary = Color(0xFF0E1116),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF171B22),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF1F2530),
    onSurfaceVariant = Color(0xFFA3ACBA),
    surfaceContainer = Color(0xFF171B22),
    surfaceContainerHigh = Color(0xFF1F2530),
    outline = Color(0xFF6B7587),
    secondary = Color(0xFF7AB8FF),
    onSecondary = Color(0xFF0E1116)
)

private val lightScheme = lightColorScheme(
    primary = Color(0xFFB93D0B),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAF7),
    onBackground = Color(0xFF12161C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF12161C),
    surfaceVariant = Color(0xFFF1F2F4),
    onSurfaceVariant = Color(0xFF525B69),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1F2F4),
    outline = Color(0xFF7A8494),
    secondary = Color(0xFF1D5FD1),
    onSecondary = Color(0xFFFFFFFF)
)

val LocalKoliKajaColors = staticCompositionLocalOf { darkTokens }

/** Dark theme by default (DESIGN.md); a light theme setting comes later. */
@Composable
fun KoliKajaTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalKoliKajaColors provides if (darkTheme) darkTokens else lightTokens) {
        MaterialTheme(colorScheme = if (darkTheme) darkScheme else lightScheme, content = content)
    }
}
