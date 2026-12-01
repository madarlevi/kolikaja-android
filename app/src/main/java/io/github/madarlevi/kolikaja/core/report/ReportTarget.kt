// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.report

import androidx.annotation.StringRes
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.CreateReportRequest
import io.github.madarlevi.kolikaja.api.models.ReportReason
import io.github.madarlevi.kolikaja.api.models.ReportTargetType
import io.github.madarlevi.kolikaja.core.network.ApiError
import io.github.madarlevi.kolikaja.core.network.ApiResult
import io.github.madarlevi.kolikaja.core.ui.MealPhotoChoice
import io.github.madarlevi.kolikaja.core.ui.messageRes
import java.util.UUID

/** What a report is about: the contract's `target_type` and `target_id`. */
data class ReportTarget(val type: ReportTargetType, val id: UUID)

/** A user photo is reported by its own id. */
fun userPhotoTarget(photoId: UUID): ReportTarget = ReportTarget(ReportTargetType.PHOTO, photoId)

/** The internet photo has no id of its own: it is reported through the meal it illustrates. */
fun stockPhotoTarget(mealId: UUID): ReportTarget = ReportTarget(ReportTargetType.STOCK_PHOTO, mealId)

/** The report target of the photo a meal currently shows, or null when it shows none. */
fun reportTargetFor(choice: MealPhotoChoice, mealId: UUID): ReportTarget? = when (choice) {
    is MealPhotoChoice.User -> userPhotoTarget(choice.photo.id)
    is MealPhotoChoice.Stock -> stockPhotoTarget(mealId)
    MealPhotoChoice.None -> null
}

/** Longest `details` text the contract accepts. */
const val REPORT_DETAILS_MAX = 1000

/** Blank details are left out; longer text is cut to the contract's limit. */
fun reportRequest(target: ReportTarget, reason: ReportReason, details: String): CreateReportRequest =
    CreateReportRequest(target.type, target.id, reason, details.trim().take(REPORT_DETAILS_MAX).ifEmpty { null })

/** The reasons in the order the sheet lists them. */
val reportReasons: List<ReportReason> = listOf(
    ReportReason.INAPPROPRIATE,
    ReportReason.NOT_SUITABLE,
    ReportReason.SPAM,
    ReportReason.HARASSMENT,
    ReportReason.HATE_SPEECH,
    ReportReason.MISINFORMATION,
    ReportReason.OTHER
)

@StringRes
fun ReportReason.label(): Int = when (this) {
    ReportReason.SPAM -> R.string.report_reason_spam
    ReportReason.HARASSMENT -> R.string.report_reason_harassment
    ReportReason.HATE_SPEECH -> R.string.report_reason_hate_speech
    ReportReason.INAPPROPRIATE -> R.string.report_reason_inappropriate
    ReportReason.MISINFORMATION -> R.string.report_reason_misinformation
    ReportReason.NOT_SUITABLE -> R.string.report_reason_not_suitable
    ReportReason.OTHER -> R.string.report_reason_other
}

/** The snackbar text after sending a report: thanks, "already reported" (409) or the general error text. */
@StringRes
fun reportOutcomeRes(result: ApiResult<*>): Int = when (result) {
    is ApiResult.Ok -> R.string.report_sent
    is ApiResult.Err -> reportErrorRes(result.error)
}

@StringRes
fun reportErrorRes(error: ApiError): Int =
    if (error.code == "already_reported") R.string.report_already_reported else error.messageRes()
