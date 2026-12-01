// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.api.models.PhotoRef
import io.github.madarlevi.kolikaja.api.models.StockPhoto
import java.net.URI

private const val IMAGE_HOST = "images.unsplash.com"
private const val LINK_HOST = "unsplash.com"
private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")
private const val OPAQUE = 0xFF000000L
private const val HEX_RADIX = 16

private fun isHttpsUrlOn(url: String, host: String): Boolean {
    if (!url.startsWith("https://$host/")) return false
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme == "https" && uri.host == host && uri.userInfo == null
}

/** Stock photo images are loaded only from the Unsplash image CDN, over https. */
fun isStockImageUrl(url: String): Boolean = isHttpsUrlOn(url, IMAGE_HOST)

/** Credit links open only on unsplash.com, over https. */
fun isStockLinkUrl(url: String): Boolean = isHttpsUrlOn(url, LINK_HOST)

/** "#RRGGBB" as an opaque ARGB int, or null for anything else. */
fun parseStockColor(color: String?): Int? =
    if (color != null && HEX_COLOR.matches(color)) (OPAQUE or color.substring(1).toLong(HEX_RADIX)).toInt() else null

/** A stock photo whose URLs passed the guards; link URLs are null when they did not. */
data class StockPhotoView(
    val imageUrl: String,
    val thumbUrl: String,
    val colorArgb: Int?,
    val authorName: String,
    val authorUrl: String?,
    val photoUrl: String?
)

/**
 * Guards a server-provided stock photo; null when its image URLs or its credit links are not acceptable.
 * Unsplash requires a linked credit wherever a photo is shown, so a photo without valid links is not shown.
 */
fun StockPhoto.toView(): StockPhotoView? {
    val image = imageUrl.toString()
    val thumb = thumbUrl.toString()
    val author = authorUrl.toString()
    val page = photoUrl.toString()
    val imagesOk = listOf(image, thumb).all(::isStockImageUrl)
    val linksOk = listOf(author, page).all(::isStockLinkUrl)
    if (!imagesOk || !linksOk) return null
    return StockPhotoView(
        imageUrl = image,
        thumbUrl = thumb,
        colorArgb = parseStockColor(color),
        authorName = authorName,
        authorUrl = author,
        photoUrl = page
    )
}

/** What a meal shows in its photo area. */
sealed interface MealPhotoChoice {
    /** A user photo (served by the KoliKaja server and needs authentication). */
    data class User(val photo: PhotoRef) : MealPhotoChoice

    data class Stock(val photo: StockPhotoView) : MealPhotoChoice

    data object None : MealPhotoChoice
}

/** Cover photo first, then a valid stock photo, then nothing (the placeholder). */
fun choosePhoto(cover: PhotoRef?, stock: StockPhoto?): MealPhotoChoice {
    if (cover != null) return MealPhotoChoice.User(cover)
    val view = stock?.toView() ?: return MealPhotoChoice.None
    return MealPhotoChoice.Stock(view)
}
