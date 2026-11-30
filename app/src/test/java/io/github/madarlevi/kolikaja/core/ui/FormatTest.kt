// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.core.network.ApiError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class FormatTest {
    @Test
    fun averageUsesTheLocaleSeparator() {
        assertEquals("4,3", formatAverage(BigDecimal("4.33"), Locale.forLanguageTag("hu-HU")))
        assertEquals("4.3", formatAverage(BigDecimal("4.33"), Locale.ENGLISH))
        assertEquals("5,0", formatAverage(BigDecimal("5"), Locale.forLanguageTag("hu-HU")))
        assertEquals("2.5", formatAverage(BigDecimal("2.45"), Locale.ENGLISH))
    }

    @Test
    fun fiveRatingLabels() {
        assertEquals(5, ratingLabels.size)
        assertEquals(5, ratingLabels.toSet().size)
    }

    @Test
    fun errorCodesMapToMessages() {
        assertEquals(
            R.string.error_network,
            ApiError.network.messageRes()
        )
        assertEquals(
            R.string.error_rating_closed,
            ApiError(ApiError.Kind.HTTP, 409, "rating_closed").messageRes()
        )
        assertEquals(
            R.string.auth_setup_required,
            ApiError(ApiError.Kind.HTTP, 403, "setup_required").messageRes()
        )
        assertEquals(
            R.string.error_generic,
            ApiError(ApiError.Kind.HTTP, 500, "something_new").messageRes()
        )
    }
}
