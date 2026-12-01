// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.api.models.PhotoRef
import io.github.madarlevi.kolikaja.api.models.PhotoReview
import io.github.madarlevi.kolikaja.api.models.PhotoUrls
import io.github.madarlevi.kolikaja.api.models.StockPhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.util.UUID

class StockPhotosTest {
    private fun stock(
        image: String = "https://images.unsplash.com/photo-1?w=1080",
        thumb: String = "https://images.unsplash.com/photo-1?w=400",
        author: String = "https://unsplash.com/@jane?utm_source=kolikaja",
        page: String = "https://unsplash.com/photos/abc?utm_source=kolikaja",
        color: String? = "#336699"
    ) = StockPhoto(
        source = StockPhoto.Source.UNSPLASH,
        imageUrl = URI(image),
        thumbUrl = URI(thumb),
        width = 1080,
        height = 720,
        color = color,
        authorName = "Jane Doe",
        authorUrl = URI(author),
        photoUrl = URI(page)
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
    fun validStockPhotoIsKept() {
        val view = stock().toView()!!
        assertEquals("https://images.unsplash.com/photo-1?w=400", view.thumbUrl)
        assertEquals(0xFF336699.toInt(), view.colorArgb)
        assertEquals("https://unsplash.com/@jane?utm_source=kolikaja", view.authorUrl)
    }

    @Test
    fun badImageUrlMeansNoPhoto() {
        assertNull(stock(image = "https://evil.com/a.jpg").toView())
        assertNull(stock(thumb = "http://images.unsplash.com/a.jpg").toView())
    }

    @Test
    fun badCreditLinksMeanNoPhoto() {
        // Unsplash requires linked credit, so a photo without valid links is not shown at all.
        assertNull(stock(author = "https://evil.com/@jane").toView())
        assertNull(stock(page = "javascript:alert(1)").toView())
    }

    @Test
    fun badColourIsIgnored() {
        val view = stock(color = "nope").toView()!!
        assertNull(view.colorArgb)
        assertEquals("Jane Doe", view.authorName)
    }

    @Test
    fun choiceWithoutAnyPhotoIsNone() {
        assertEquals(MealPhotoChoice.None, choosePhoto(null, null))
        assertEquals(MealPhotoChoice.None, choosePhoto(null, stock(image = "https://evil.com/a.jpg")))
    }

    @Test
    fun stockIsChosenWithoutCover() {
        assertTrue(choosePhoto(null, stock()) is MealPhotoChoice.Stock)
    }

    @Test
    fun coverWinsOverStock() {
        val cover = PhotoRef(UUID.randomUUID(), 800, 600, PhotoUrls("/t", "/m", "/l"), PhotoReview(PhotoReview.State.APPROVED, 3, 1, null))
        assertEquals(MealPhotoChoice.User(cover), choosePhoto(cover, stock()))
        assertEquals(MealPhotoChoice.User(cover), choosePhoto(cover, null))
    }
}
