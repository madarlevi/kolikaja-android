// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.api.models.MealCoverMode
import io.github.madarlevi.kolikaja.api.models.PhotoRef
import io.github.madarlevi.kolikaja.api.models.StockPhoto
import io.github.madarlevi.kolikaja.api.models.StockPhotoCandidate
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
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

private fun isHttpsLink(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null
}

/** Unsplash images are loaded directly, only from the Unsplash image CDN, over https. */
fun isStockImageUrl(url: String): Boolean = isHttpsUrlOn(url, IMAGE_HOST)

/** Unsplash credit links open only on unsplash.com, over https. */
fun isStockLinkUrl(url: String): Boolean = isHttpsUrlOn(url, LINK_HOST)

/** "#RRGGBB" as an opaque ARGB int, or null for anything else. */
fun parseStockColor(color: String?): Int? =
    if (color != null && HEX_COLOR.matches(color)) (OPAQUE or color.substring(1).toLong(HEX_RADIX)).toInt() else null

/** The name of a source as shown in the credit line. */
fun StockPhotoSource.displayName(): String = when (this) {
    StockPhotoSource.UNSPLASH -> "Unsplash"
    StockPhotoSource.WIKIMEDIA -> "Wikimedia Commons"
    StockPhotoSource.OPENVERSE -> "Openverse"
    StockPhotoSource.PEXELS -> "Pexels"
    StockPhotoSource.PIXABAY -> "Pixabay"
}

/** Who made the photo, where it comes from and under which licence; links are null when they did not pass the guards. */
data class StockCredit(
    val source: StockPhotoSource,
    val authorName: String,
    val authorUrl: String?,
    val photoUrl: String?,
    val licenseName: String,
    val licenseUrl: String?
)

/**
 * A stock photo whose URLs passed the guards. [viaServer] is true when the images are served by the KoliKaja
 * server (other sources than Unsplash, and previews of search results): they need the authenticated image
 * loader and are absolute URLs on the saved server's origin. Otherwise they are Unsplash CDN URLs.
 */
data class StockPhotoView(
    val imageUrl: String,
    val thumbUrl: String,
    val viaServer: Boolean,
    val colorArgb: Int?,
    val credit: StockCredit
)

/** "Fotó: Author / Source · Licence" as plain text (the screen adds the links). */
fun creditPlainText(prefix: String, credit: StockCredit): String = buildString {
    append(prefix).append(credit.authorName).append(" / ").append(credit.source.displayName())
    if (credit.licenseName.isNotBlank()) append(" · ").append(credit.licenseName)
}

/** The fields of a server-provided stock photo or search candidate (both have the same shape). */
data class StockFields(
    val source: StockPhotoSource,
    val imageUrl: String,
    val thumbUrl: String,
    val color: String?,
    val credit: StockCredit
)

private fun guarded(fields: StockFields, links: (String?) -> String?): StockCredit = fields.credit.copy(
    authorUrl = links(fields.credit.authorUrl),
    photoUrl = links(fields.credit.photoUrl),
    licenseUrl = links(fields.credit.licenseUrl)
)

/** Image URL to load and whether the server serves it; null for URLs that are neither Unsplash nor on the server. */
private fun resolveImage(url: String, serverUrl: String?): Pair<String, Boolean>? {
    if (isStockImageUrl(url)) return url to false
    return resolvePhotoUrl(serverUrl, url)?.let { it to true }
}

/**
 * Guards a stock photo: images must be Unsplash CDN URLs or paths on the saved server (anything else is
 * refused); Unsplash credit links must be on unsplash.com and a photo without them is not shown (Unsplash
 * requires a linked credit); links of other sources only have to be https and are plain text otherwise.
 */
fun stockView(fields: StockFields, serverUrl: String?): StockPhotoView? {
    val image = resolveImage(fields.imageUrl, serverUrl)
    val thumb = resolveImage(fields.thumbUrl, serverUrl)
    // Both images come from the same place: both on Unsplash or both on the server.
    if (image == null || thumb == null || image.second != thumb.second) return null
    val unsplash = fields.source == StockPhotoSource.UNSPLASH
    val guard: (String?) -> String? = { link ->
        link?.takeIf { if (unsplash) isStockLinkUrl(it) else isHttpsLink(it) }
    }
    val checked = guarded(fields, guard)
    // The Unsplash author and photo links are required; the licence link is optional.
    if (unsplash && (checked.authorUrl == null || checked.photoUrl == null)) return null
    return StockPhotoView(image.first, thumb.first, image.second, parseStockColor(fields.color), checked)
}

private fun stockCredit(
    source: StockPhotoSource,
    author: Triple<String, URI, URI>,
    license: Pair<String, URI?>
) = StockCredit(source, author.first, author.second.toString(), author.third.toString(), license.first, license.second?.toString())

fun StockPhoto.toView(serverUrl: String?): StockPhotoView? {
    val credit = stockCredit(source, Triple(authorName, authorUrl, photoUrl), licenseName to licenseUrl)
    return stockView(StockFields(source, imageUrl, thumbUrl, color, credit), serverUrl)
}

fun StockPhotoCandidate.toView(serverUrl: String?): StockPhotoView? {
    val credit = stockCredit(source, Triple(authorName, authorUrl, photoUrl), licenseName to licenseUrl)
    return stockView(StockFields(source, imageUrl, thumbUrl, color, credit), serverUrl)
}

/** What a meal shows in its photo area. */
sealed interface MealPhotoChoice {
    /** A user photo (served by the KoliKaja server and needs authentication). */
    data class User(val photo: PhotoRef) : MealPhotoChoice

    data class Stock(val photo: StockPhotoView) : MealPhotoChoice

    data object None : MealPhotoChoice
}

/**
 * `none`: no photo at all (not even an internet photo). `photo` and `auto`: the cover photo the server gives
 * first (it already applied the pin or the community review), then a valid stock photo, then nothing.
 */
fun choosePhoto(mode: MealCoverMode, cover: PhotoRef?, stock: StockPhoto?, serverUrl: String?): MealPhotoChoice {
    if (mode == MealCoverMode.NONE) return MealPhotoChoice.None
    if (cover != null) return MealPhotoChoice.User(cover)
    val view = stock?.toView(serverUrl) ?: return MealPhotoChoice.None
    return MealPhotoChoice.Stock(view)
}
