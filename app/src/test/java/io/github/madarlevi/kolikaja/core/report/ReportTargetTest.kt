// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.report

import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.PhotoRef
import io.github.madarlevi.kolikaja.api.models.PhotoReview
import io.github.madarlevi.kolikaja.api.models.PhotoUrls
import io.github.madarlevi.kolikaja.api.models.ReportReason
import io.github.madarlevi.kolikaja.api.models.ReportTargetType
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.ui.MealPhotoChoice
import io.github.madarlevi.kolikaja.core.ui.StockCredit
import io.github.madarlevi.kolikaja.core.ui.StockPhotoView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ReportTargetTest {
    private val mealId = UUID.randomUUID()
    private val photoId = UUID.randomUUID()
    private val cover = PhotoRef(photoId, 800, 600, PhotoUrls("/t", "/m", "/l"), PhotoReview(PhotoReview.State.TRIAL, 0, 0, null))
    private val credit = StockCredit(StockPhotoSource.UNSPLASH, "Jane", null, null, "Unsplash License", null)
    private val stock = StockPhotoView("https://images.unsplash.com/a", "https://images.unsplash.com/b", false, null, credit)

    @Test
    fun userPhotoIsReportedByItsOwnId() {
        assertEquals(ReportTarget(ReportTargetType.PHOTO, photoId), reportTargetFor(MealPhotoChoice.User(cover), mealId))
    }

    @Test
    fun internetPhotoIsReportedThroughTheMeal() {
        assertEquals(ReportTarget(ReportTargetType.STOCK_PHOTO, mealId), reportTargetFor(MealPhotoChoice.Stock(stock), mealId))
    }

    @Test
    fun noPhotoHasNothingToReport() {
        assertNull(reportTargetFor(MealPhotoChoice.None, mealId))
    }

    @Test
    fun requestCarriesTargetReasonAndTrimmedDetails() {
        val request = reportRequest(userPhotoTarget(photoId), ReportReason.NOT_SUITABLE, "  not food \n")
        assertEquals(ReportTargetType.PHOTO, request.targetType)
        assertEquals(photoId, request.targetId)
        assertEquals(ReportReason.NOT_SUITABLE, request.reason)
        assertEquals("not food", request.details)
    }

    @Test
    fun blankDetailsAreLeftOutAndLongDetailsAreCut() {
        assertNull(reportRequest(stockPhotoTarget(mealId), ReportReason.OTHER, "   ").details)
        val long = reportRequest(stockPhotoTarget(mealId), ReportReason.OTHER, "x".repeat(REPORT_DETAILS_MAX + 50)).details
        assertEquals(REPORT_DETAILS_MAX, long?.length)
    }

    @Test
    fun everyReasonIsOfferedOnceIncludingNotSuitable() {
        assertEquals(ReportReason.entries.toSet(), reportReasons.toSet())
        assertEquals(ReportReason.entries.size, reportReasons.size)
        assertTrue(ReportReason.NOT_SUITABLE in reportReasons)
        assertEquals(R.string.report_reason_not_suitable, ReportReason.NOT_SUITABLE.label())
    }

    @Test
    fun outcomeMessages() {
        assertEquals(R.string.report_sent, reportOutcomeRes(ApiResult.Ok(Unit)))
        assertEquals(
            R.string.report_already_reported,
            reportOutcomeRes(ApiResult.Err(ApiError(ApiError.Kind.HTTP, 409, "already_reported")))
        )
        assertEquals(R.string.error_network, reportOutcomeRes(ApiResult.Err(ApiError.network)))
        assertEquals(
            R.string.error_suspended,
            reportOutcomeRes(ApiResult.Err(ApiError(ApiError.Kind.HTTP, 403, "suspended")))
        )
    }
}
