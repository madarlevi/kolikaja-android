// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.photo

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/** The picture could not be decoded or re-encoded (unsupported format, damaged file, out of memory). */
class ImagePrepareException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A re-encoded JPEG in the cache directory; the caller deletes [file] after the upload. */
data class PreparedImage(val file: File, val width: Int, val height: Int)

private const val UPLOAD_DIR = "upload"

/**
 * Turns the picture the user chose into the file that is uploaded: decoded with bounds first (no huge
 * bitmap in memory), turned upright by its EXIF orientation, downscaled to at most [MAX_UPLOAD_SIDE] and
 * re-encoded as JPEG. The new file carries no metadata: no EXIF, GPS or camera data leaves the phone
 * (the server removes metadata again).
 */
suspend fun prepareUploadImage(context: Context, source: Uri): PreparedImage = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val bounds = readBounds(resolver, source)
    val transform = exifTransform(readOrientation(resolver, source))
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight) }
    val outDir = File(context.cacheDir, UPLOAD_DIR).apply { mkdirs() }
    val out = File(outDir, "photo-${UUID.randomUUID()}.jpg")
    var done = false
    try {
        val decoded = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: fail("not a readable image")
        encodeUpright(decoded, transform, out).also { done = true }
    } catch (e: IOException) {
        throw ImagePrepareException("could not write the image", e)
    } catch (e: OutOfMemoryError) {
        throw ImagePrepareException("not enough memory for the image", e)
    } finally {
        if (!done) out.delete()
    }
}

/** Image size without decoding the pixels; fails for anything the platform cannot read. */
private fun readBounds(resolver: ContentResolver, source: Uri): BitmapFactory.Options {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) } }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) fail("not a readable image")
    return bounds
}

/** The EXIF orientation tag, or normal when there is none or it cannot be read. */
private fun readOrientation(resolver: ContentResolver, source: Uri): Int = runCatching {
    resolver.openInputStream(source)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }
}.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

/** Turns [decoded] upright, scales it and writes it to [out] as JPEG; recycles every bitmap it used. */
private fun encodeUpright(decoded: Bitmap, transform: ExifTransform, out: File): PreparedImage {
    var result: Bitmap? = null
    try {
        val bitmap = uprightAndScaled(decoded, transform).also { result = it }
        FileOutputStream(out).use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, UPLOAD_JPEG_QUALITY, stream)) fail("could not encode the image")
        }
        return PreparedImage(out, bitmap.width, bitmap.height)
    } finally {
        result?.let { if (it !== decoded) it.recycle() }
        decoded.recycle()
    }
}

private fun fail(message: String): Nothing = throw ImagePrepareException(message)

/**
 * [decoded] (possibly subsampled by the decoder) turned upright and scaled down so that its long side is
 * at most [MAX_UPLOAD_SIDE] (never up). Transparent pixels become white because JPEG has no alpha.
 */
private fun uprightAndScaled(decoded: Bitmap, transform: ExifTransform): Bitmap {
    val target = downscaledSize(decoded.width, decoded.height)
    val matrix = Matrix()
    if (transform.rotationDegrees != 0) matrix.postRotate(transform.rotationDegrees.toFloat())
    if (transform.flipHorizontal) matrix.postScale(-1f, 1f)
    val scale = target.width.toFloat() / decoded.width
    if (scale < 1f) matrix.postScale(scale, scale)
    val turned = if (matrix.isIdentity) decoded else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (!turned.hasAlpha()) return turned
    val flat = Bitmap.createBitmap(turned.width, turned.height, Bitmap.Config.ARGB_8888)
    Canvas(flat).apply {
        drawColor(Color.WHITE)
        drawBitmap(turned, 0f, 0f, null)
    }
    if (turned !== decoded) turned.recycle()
    return flat
}
