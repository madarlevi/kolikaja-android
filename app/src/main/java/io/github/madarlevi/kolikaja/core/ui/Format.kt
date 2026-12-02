// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.annotation.StringRes
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.Allergen
import io.github.madarlevi.kolikaja.api.models.MealPeriod
import io.github.madarlevi.kolikaja.core.network.ApiError
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** String resources of the five rating labels (index 0 = value 1). */
val ratingLabels: List<Int> = listOf(
    R.string.rating_label_1,
    R.string.rating_label_2,
    R.string.rating_label_3,
    R.string.rating_label_4,
    R.string.rating_label_5
)

/** "4,3" in Hungarian, "4.3" in English (DESIGN.md §4.3). */
fun formatAverage(value: BigDecimal, locale: Locale): String {
    val format = NumberFormat.getNumberInstance(locale)
    format.minimumFractionDigits = 1
    format.maximumFractionDigits = 1
    return format.format(value.setScale(1, RoundingMode.HALF_UP))
}

@StringRes
fun MealPeriod.label(): Int = when (this) {
    MealPeriod.BREAKFAST -> R.string.period_breakfast
    MealPeriod.LUNCH -> R.string.period_lunch
    MealPeriod.DINNER -> R.string.period_dinner
    MealPeriod.ALL_DAY -> R.string.period_all_day
}

@StringRes
fun Allergen.label(): Int = when (this) {
    Allergen.GLUTEN -> R.string.allergen_gluten
    Allergen.CRUSTACEANS -> R.string.allergen_crustaceans
    Allergen.EGGS -> R.string.allergen_eggs
    Allergen.FISH -> R.string.allergen_fish
    Allergen.PEANUTS -> R.string.allergen_peanuts
    Allergen.SOYBEANS -> R.string.allergen_soybeans
    Allergen.MILK -> R.string.allergen_milk
    Allergen.TREE_NUTS -> R.string.allergen_tree_nuts
    Allergen.CELERY -> R.string.allergen_celery
    Allergen.MUSTARD -> R.string.allergen_mustard
    Allergen.SESAME -> R.string.allergen_sesame
    Allergen.SULPHITES -> R.string.allergen_sulphites
    Allergen.LUPIN -> R.string.allergen_lupin
    Allergen.MOLLUSCS -> R.string.allergen_molluscs
}

/** User-facing message for an API error (error codes of the contract). */
@StringRes
fun ApiError.messageRes(): Int = when {
    kind == ApiError.Kind.NETWORK -> R.string.error_network
    kind == ApiError.Kind.UNEXPECTED -> R.string.error_generic
    else -> when (code) {
        "rate_limited" -> R.string.error_rate_limited
        "session_revoked", "unauthenticated", "invalid_token" -> R.string.error_session_ended
        "invalid_credentials" -> R.string.auth_invalid_credentials
        "already_exists" -> R.string.auth_email_taken
        "forbidden" -> R.string.error_forbidden
        "not_found" -> R.string.error_not_found
        "suspended" -> R.string.error_suspended
        "banned" -> R.string.error_banned
        "account_banned" -> R.string.error_account_banned
        "rating_closed" -> R.string.error_rating_closed
        "setup_required" -> R.string.auth_setup_required
        "invitation_required" -> R.string.dormitories_invitation_required
        "validation_failed" -> R.string.error_validation
        "feature_disabled" -> R.string.error_feature_disabled
        "photo_upload_blocked" -> R.string.error_photo_upload_blocked
        "payload_too_large" -> R.string.error_photo_too_large
        "unsupported_media_type" -> R.string.error_photo_unsupported
        "image_rejected" -> R.string.error_image_rejected
        "already_reported" -> R.string.report_already_reported
        "conflict" -> R.string.error_conflict
        "last_admin" -> R.string.error_last_admin
        "service_unavailable" -> R.string.error_service_unavailable
        else -> statusMessageRes(status)
    }
}

/** A reverse proxy can refuse an upload before the API answers, without the error envelope. */
@StringRes
private fun statusMessageRes(status: Int): Int = when (status) {
    HTTP_PAYLOAD_TOO_LARGE -> R.string.error_photo_too_large
    HTTP_UNSUPPORTED_MEDIA_TYPE -> R.string.error_photo_unsupported
    else -> R.string.error_generic
}

private const val HTTP_PAYLOAD_TOO_LARGE = 413
private const val HTTP_UNSUPPORTED_MEDIA_TYPE = 415

/** Message for a field reason of a 422 response, or null for no message. */
@StringRes
fun fieldReasonRes(reason: String?): Int? = when (reason) {
    null -> null
    "too_short" -> R.string.field_too_short
    "too_long" -> R.string.field_too_long
    "too_common" -> R.string.field_too_common
    else -> R.string.field_invalid
}
