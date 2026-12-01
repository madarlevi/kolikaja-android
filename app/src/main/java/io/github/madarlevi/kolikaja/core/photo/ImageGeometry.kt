// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.photo

import androidx.exifinterface.media.ExifInterface

/** Longest side of an uploaded photo; the server stores 2048 px at most, so more would be wasted bytes. */
const val MAX_UPLOAD_SIDE = 2048

/** JPEG quality of the re-encoded upload. */
const val UPLOAD_JPEG_QUALITY = 85

private const val ROTATE_90 = 90
private const val ROTATE_180 = 180
private const val ROTATE_270 = 270

/** Rotate clockwise by [rotationDegrees] first, then mirror left-right when [flipHorizontal]. */
data class ExifTransform(val rotationDegrees: Int, val flipHorizontal: Boolean) {
    /** True when width and height trade places. */
    val swapsAxes: Boolean get() = rotationDegrees == ROTATE_90 || rotationDegrees == ROTATE_270

    val isIdentity: Boolean get() = rotationDegrees == 0 && !flipHorizontal
}

/** The transform that turns a photo with this EXIF orientation upright; unknown values change nothing. */
fun exifTransform(orientation: Int): ExifTransform = when (orientation) {
    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> ExifTransform(0, true)
    ExifInterface.ORIENTATION_ROTATE_180 -> ExifTransform(ROTATE_180, false)
    ExifInterface.ORIENTATION_FLIP_VERTICAL -> ExifTransform(ROTATE_180, true)
    ExifInterface.ORIENTATION_TRANSPOSE -> ExifTransform(ROTATE_90, true)
    ExifInterface.ORIENTATION_ROTATE_90 -> ExifTransform(ROTATE_90, false)
    ExifInterface.ORIENTATION_TRANSVERSE -> ExifTransform(ROTATE_270, true)
    ExifInterface.ORIENTATION_ROTATE_270 -> ExifTransform(ROTATE_270, false)
    else -> ExifTransform(0, false)
}

/** Width and height in pixels. */
data class PixelSize(val width: Int, val height: Int)

/**
 * The size after downscaling so that the long side is at most [maxSide], keeping the aspect ratio.
 * Smaller images keep their size (never upscaled); no side becomes smaller than 1 px.
 */
fun downscaledSize(width: Int, height: Int, maxSide: Int = MAX_UPLOAD_SIDE): PixelSize {
    val longSide = maxOf(width, height)
    if (longSide <= maxSide) return PixelSize(width, height)
    val factor = maxSide.toDouble() / longSide
    return PixelSize(
        width = Math.round(width * factor).toInt().coerceAtLeast(1),
        height = Math.round(height * factor).toInt().coerceAtLeast(1)
    )
}

/**
 * The largest power-of-two `inSampleSize` that still leaves the long side at least at the target size,
 * so the decoder saves memory and the final exact scaling only ever scales down.
 */
fun sampleSizeFor(width: Int, height: Int, maxSide: Int = MAX_UPLOAD_SIDE): Int {
    val longSide = maxOf(width, height)
    var sample = 1
    while (longSide / (sample * 2) >= maxSide) sample *= 2
    return sample
}
