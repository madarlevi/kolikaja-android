// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.feature.meal

import io.github.madarlevi.kolikaja.core.network.ApiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime
import java.time.ZoneOffset

class CommentsLogicTest {
    private val posted = OffsetDateTime.of(2026, 12, 2, 12, 0, 0, 0, ZoneOffset.UTC)

    @Test
    fun editIsOfferedInsideTheFifteenMinuteWindow() {
        assertTrue(canEditComment(true, posted, posted))
        assertTrue(canEditComment(true, posted, posted.plusMinutes(14).plusSeconds(59)))
        assertTrue(canEditComment(true, posted, posted.plusMinutes(15)))
    }

    @Test
    fun editIsHiddenAfterTheWindow() {
        assertFalse(canEditComment(true, posted, posted.plusMinutes(15).plusSeconds(1)))
        assertFalse(canEditComment(true, posted, posted.plusDays(1)))
    }

    @Test
    fun editNeedsThePermissionOfTheServer() {
        assertFalse(canEditComment(false, posted, posted))
    }

    @Test
    fun windowComparesInstantsNotOffsets() {
        val local = posted.withOffsetSameInstant(ZoneOffset.ofHours(2))
        assertTrue(canEditComment(true, local, posted.plusMinutes(10)))
        assertFalse(canEditComment(true, local, posted.plusMinutes(20)))
    }

    @Test
    fun bodyLengthRules() {
        assertFalse(isCommentBodyValid(""))
        assertFalse(isCommentBodyValid("   \n "))
        assertTrue(isCommentBodyValid("a"))
        assertTrue(isCommentBodyValid("a".repeat(COMMENT_MAX)))
        assertFalse(isCommentBodyValid("a".repeat(COMMENT_MAX + 1)))
        assertTrue(isCommentBodyValid("  " + "a".repeat(COMMENT_MAX) + "  "))
    }

    @Test
    fun featureDisabledIsA403WithThatCode() {
        assertTrue(ApiError(ApiError.Kind.HTTP, status = 403, code = "feature_disabled").isFeatureDisabled())
        assertFalse(ApiError(ApiError.Kind.HTTP, status = 403, code = "forbidden").isFeatureDisabled())
        assertFalse(ApiError(ApiError.Kind.HTTP, status = 409, code = "conflict").isFeatureDisabled())
        assertEquals(15L, COMMENT_EDIT_WINDOW.toMinutes())
    }
}
