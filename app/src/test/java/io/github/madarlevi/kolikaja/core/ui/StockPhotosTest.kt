// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.api.models.MealCoverMode
import io.github.madarlevi.kolikaja.api.models.PhotoRef
import io.github.madarlevi.kolikaja.api.models.PhotoReview
import io.github.madarlevi.kolikaja.api.models.PhotoUrls
import io.github.madarlevi.kolikaja.api.models.StockPhoto
import io.github.madarlevi.kolikaja.api.models.StockPhotoCandidate
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.util.UUID

class StockPhotosTest {
    private val server = "https://kolikaja.example.org"
    private val storedPath = "/api/v1/dormitories/d1/stock-images/i1/medium"
    private val thumbPath = "/api/v1/dormitories/d1/stock-images/i1/thumb"
    private val review = PhotoReview(PhotoReview.State.APPROVED, 3, 1, null)
    private val cover = PhotoRef(UUID.randomUUID(), 800, 600, PhotoUrls("/t", "/m", "/l"), review)

    private fun unsplash(
        image: String = "https://images.unsplash.com/photo-1?w=1080",
        thumb: String = "https://images.unsplash.com/photo-1?w=400",
        author: String = "https://unsplash.com/@jane?utm_source=kolikaja",
        page: String = "https://unsplash.com/photos/abc?utm_source=kolikaja",
        color: String? = "#336699"
    ) = stock(StockPhotoSource.UNSPLASH, image, thumb, author, page, color)

    private fun stock(
        source: StockPhotoSource,
        image: String,
        thumb: String,
        author: String = "https://commons.wikimedia.org/wiki/User:Jane",
        page: String = "https://commons.wikimedia.org/wiki/File:Soup.jpg",
        color: String? = null,
        licenseUrl: String? = "https://creativecommons.org/licenses/by/4.0/"
    ) = StockPhoto(
        source = source,
        imageUrl = image,
        thumbUrl = thumb,
        width = 1080,
        height = 720,
        color = color,
        authorName = "Jane Doe",
        authorUrl = URI(author),
        photoUrl = URI(page),
        licenseName = "CC BY 4.0",
        licenseUrl = licenseUrl?.let { URI(it) }
    )

    @Test
    fun imageUrlGuard() {
        assertTrue(isStockImageUrl("https://images.unsplash.com/photo-1?w=400"))
        val bad = listOf(
            "http://images.unsplash.com/photo-1",
            "https://images.unsplash.com.evil.com/x",
            "https://evil.com/https://images.unsplash.com/x",
            "https://images.unsplash.com@evil.com/x",
            "https://user@images.unsplash.com/x",
            "https://unsplash.com/photo",
            "https://images.unsplash.com",
            "file:///x"
        )
        for (url in bad) assertFalse(url, isStockImageUrl(url))
    }

    @Test
    fun linkUrlGuard() {
        assertTrue(isStockLinkUrl("https://unsplash.com/@jane?utm_source=x"))
        for (url in listOf("http://unsplash.com/x", "https://images.unsplash.com/x", "https://unsplash.com.evil.com/", "intent://x")) {
            assertFalse(url, isStockLinkUrl(url))
        }
    }

    @Test
    fun colorParsing() {
        assertEquals(0xFF336699.toInt(), parseStockColor("#336699"))
        assertEquals(0xFFAABBCC.toInt(), parseStockColor("#aabbcc"))
        for (c in listOf(null, "", "336699", "#369", "#33669900", "#GGGGGG", "red")) assertNull(c, parseStockColor(c))
    }

    @Test
    fun unsplashPhotoLoadsDirectly() {
        val view = unsplash().toView(server)!!
        assertEquals("https://images.unsplash.com/photo-1?w=400", view.thumbUrl)
        assertFalse(view.viaServer)
        assertEquals(0xFF336699.toInt(), view.colorArgb)
        assertEquals("https://unsplash.com/@jane?utm_source=kolikaja", view.credit.authorUrl)
        assertEquals(StockPhotoSource.UNSPLASH, view.credit.source)
    }

    @Test
    fun otherSourcesAreServedByTheServerWithRelativePaths() {
        for (source in StockPhotoSource.entries - StockPhotoSource.UNSPLASH) {
            val view = stock(source, storedPath, thumbPath).toView(server)!!
            assertTrue(source.toString(), view.viaServer)
            assertEquals("$server$storedPath", view.imageUrl)
            assertEquals("$server$thumbPath", view.thumbUrl)
            assertEquals(source, view.credit.source)
        }
    }

    @Test
    fun searchPreviewKeepsItsSignedQuery() {
        val preview = "/api/v1/dormitories/d1/stock-photos/preview?u=abc&e=1700000000&sig=SIGNATURE_value-1234567890"
        val candidate = StockPhotoCandidate(
            source = StockPhotoSource.PEXELS,
            imageUrl = preview,
            thumbUrl = preview,
            width = 10,
            height = 10,
            color = null,
            authorName = "Jane",
            authorUrl = URI("https://www.pexels.com/@jane"),
            photoUrl = URI("https://www.pexels.com/photo/1"),
            licenseName = "Pexels License",
            licenseUrl = URI("https://www.pexels.com/license/"),
            sourceId = "1"
        )
        val view = candidate.toView(server)!!
        assertEquals("$server$preview", view.thumbUrl)
        assertTrue(view.viaServer)
    }

    @Test
    fun foreignHostsAreRefused() {
        val hosts = listOf(
            "https://evil.com/api/v1/x.jpg",
            "http://kolikaja.example.org/api/v1/x.jpg",
            "https://kolikaja.example.org:8443/api/v1/x.jpg",
            "//evil.com/x.jpg",
            "https://images.unsplash.com.evil.com/x.jpg"
        )
        for (url in hosts) {
            assertNull(url, stock(StockPhotoSource.WIKIMEDIA, url, thumbPath).toView(server))
            assertNull(url, stock(StockPhotoSource.WIKIMEDIA, storedPath, url).toView(server))
            assertNull(url, unsplash(image = url).toView(server))
        }
    }

    @Test
    fun relativePathsNeedAServer() {
        assertNull(stock(StockPhotoSource.PIXABAY, storedPath, thumbPath).toView(null))
    }

    @Test
    fun mixedImageRoutesAreRefused() {
        assertNull(stock(StockPhotoSource.PIXABAY, storedPath, "https://images.unsplash.com/t").toView(server))
    }

    @Test
    fun unsplashPhotoWithBadImageUrlMeansNoPhoto() {
        assertNull(unsplash(image = "https://evil.com/a.jpg").toView(server))
        assertNull(unsplash(thumb = "http://images.unsplash.com/a.jpg").toView(server))
    }

    @Test
    fun unsplashPhotoWithoutValidCreditLinksMeansNoPhoto() {
        // Unsplash requires linked credit, so a photo without valid links is not shown at all.
        assertNull(unsplash(author = "https://evil.com/@jane").toView(server))
        assertNull(unsplash(page = "javascript:alert(1)").toView(server))
    }

    @Test
    fun otherSourcesKeepThePhotoButDropUnsafeLinks() {
        val view = stock(
            StockPhotoSource.OPENVERSE,
            storedPath,
            thumbPath,
            author = "javascript:alert(1)",
            page = "https://openverse.org/image/1",
            licenseUrl = "http://insecure.example.org/license"
        ).toView(server)!!
        assertNull(view.credit.authorUrl)
        assertEquals("https://openverse.org/image/1", view.credit.photoUrl)
        assertNull(view.credit.licenseUrl)
        assertEquals("Jane Doe", view.credit.authorName)
    }

    @Test
    fun creditLineNamesAuthorSourceAndLicence() {
        val view = stock(StockPhotoSource.WIKIMEDIA, storedPath, thumbPath).toView(server)!!
        assertEquals("Fotó: Jane Doe / Wikimedia Commons · CC BY 4.0", creditPlainText("Fotó: ", view.credit))
        val unsplashView = unsplash().toView(server)!!
        assertEquals("Photo: Jane Doe / Unsplash · CC BY 4.0", creditPlainText("Photo: ", unsplashView.credit))
        val withoutLicence = view.credit.copy(source = StockPhotoSource.PEXELS, licenseName = "")
        assertEquals("Fotó: Jane Doe / Pexels", creditPlainText("Fotó: ", withoutLicence))
    }

    @Test
    fun badColourIsIgnored() {
        val view = unsplash(color = "nope").toView(server)!!
        assertNull(view.colorArgb)
        assertEquals("Jane Doe", view.credit.authorName)
    }

    @Test
    fun choiceWithoutAnyPhotoIsNone() {
        assertEquals(MealPhotoChoice.None, choosePhoto(MealCoverMode.AUTO, null, null, server))
        assertEquals(MealPhotoChoice.None, choosePhoto(MealCoverMode.AUTO, null, unsplash(image = "https://evil.com/a.jpg"), server))
    }

    @Test
    fun stockIsChosenWithoutCover() {
        assertTrue(choosePhoto(MealCoverMode.AUTO, null, unsplash(), server) is MealPhotoChoice.Stock)
    }

    @Test
    fun coverWinsOverStock() {
        assertEquals(MealPhotoChoice.User(cover), choosePhoto(MealCoverMode.AUTO, cover, unsplash(), server))
        assertEquals(MealPhotoChoice.User(cover), choosePhoto(MealCoverMode.PHOTO, cover, null, server))
    }

    @Test
    fun coverModeNoneShowsNoPhotoAtAll() {
        assertEquals(MealPhotoChoice.None, choosePhoto(MealCoverMode.NONE, cover, unsplash(), server))
        assertEquals(MealPhotoChoice.None, choosePhoto(MealCoverMode.NONE, null, unsplash(), server))
    }
}
