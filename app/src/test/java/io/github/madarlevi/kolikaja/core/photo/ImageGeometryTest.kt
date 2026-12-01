// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.photo

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageGeometryTest {
    @Test
    fun orientationsMapToRotationAndMirror() {
        assertEquals(ExifTransform(0, false), exifTransform(ExifInterface.ORIENTATION_NORMAL))
        assertEquals(ExifTransform(0, true), exifTransform(ExifInterface.ORIENTATION_FLIP_HORIZONTAL))
        assertEquals(ExifTransform(180, false), exifTransform(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(ExifTransform(180, true), exifTransform(ExifInterface.ORIENTATION_FLIP_VERTICAL))
        assertEquals(ExifTransform(90, true), exifTransform(ExifInterface.ORIENTATION_TRANSPOSE))
        assertEquals(ExifTransform(90, false), exifTransform(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(ExifTransform(270, true), exifTransform(ExifInterface.ORIENTATION_TRANSVERSE))
        assertEquals(ExifTransform(270, false), exifTransform(ExifInterface.ORIENTATION_ROTATE_270))
    }

    @Test
    fun unknownOrientationChangesNothing() {
        assertTrue(exifTransform(ExifInterface.ORIENTATION_UNDEFINED).isIdentity)
        assertTrue(exifTransform(99).isIdentity)
    }

    @Test
    fun quarterTurnsSwapTheAxes() {
        assertTrue(exifTransform(ExifInterface.ORIENTATION_ROTATE_90).swapsAxes)
        assertTrue(exifTransform(ExifInterface.ORIENTATION_ROTATE_270).swapsAxes)
        assertTrue(exifTransform(ExifInterface.ORIENTATION_TRANSPOSE).swapsAxes)
        assertFalse(exifTransform(ExifInterface.ORIENTATION_ROTATE_180).swapsAxes)
        assertFalse(exifTransform(ExifInterface.ORIENTATION_FLIP_HORIZONTAL).swapsAxes)
    }

    @Test
    fun landscapeIsScaledToTheLongSide() {
        assertEquals(PixelSize(2048, 1536), downscaledSize(4000, 3000))
    }

    @Test
    fun portraitIsScaledToTheLongSide() {
        assertEquals(PixelSize(1536, 2048), downscaledSize(3000, 4000))
    }

    @Test
    fun smallImagesAreNeverUpscaled() {
        assertEquals(PixelSize(800, 600), downscaledSize(800, 600))
        assertEquals(PixelSize(2048, 2048), downscaledSize(2048, 2048))
    }

    @Test
    fun extremeAspectRatiosKeepAtLeastOnePixel() {
        assertEquals(PixelSize(2048, 1), downscaledSize(40000, 10))
    }

    @Test
    fun customLimitIsRespected() {
        assertEquals(PixelSize(1000, 500), downscaledSize(4000, 2000, maxSide = 1000))
    }

    @Test
    fun sampleSizeKeepsTheLongSideAtOrAboveTheTarget() {
        assertEquals(1, sampleSizeFor(1000, 800))
        assertEquals(1, sampleSizeFor(2048, 2048))
        assertEquals(1, sampleSizeFor(4000, 3000))
        assertEquals(2, sampleSizeFor(4096, 3000))
        assertEquals(2, sampleSizeFor(6000, 4000))
        assertEquals(4, sampleSizeFor(8192, 6000))
        assertEquals(4, sampleSizeFor(12000, 9000))
    }

    @Test
    fun sampledImageIsNeverSmallerThanTheTarget() {
        for (side in listOf(2049, 3000, 4095, 4096, 8191, 8192, 16000, 40000)) {
            val sample = sampleSizeFor(side, side / 2)
            assertTrue("side $side sample $sample", side / sample >= MAX_UPLOAD_SIDE)
        }
    }
}
