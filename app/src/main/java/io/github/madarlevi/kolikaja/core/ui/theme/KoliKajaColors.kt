// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Extra tokens of madarlevi/kolikaja docs/DESIGN.md §5.1 that Material 3 has no slot for. */
@Immutable
data class KoliKajaColors(val textMuted: Color, val ratings: List<Color>)
