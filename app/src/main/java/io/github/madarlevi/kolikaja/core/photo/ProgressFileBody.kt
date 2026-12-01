// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.photo

import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File

private const val CHUNK = 8 * 1024
private const val PERCENT = 100
private const val JPEG = "image/jpeg"

/**
 * Streams [file] as a request body (no second copy in memory) and reports the share written so far
 * (0 to 100) whenever it grows. The body can be sent again, as OkHttp needs after a token refresh.
 */
class ProgressFileBody(
    private val file: File,
    private val mediaType: MediaType = JPEG.toMediaType(),
    private val onProgress: (Int) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = file.length().coerceAtLeast(1)
        val buffer = ByteArray(CHUNK)
        var written = 0L
        var reported = -1
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                sink.write(buffer, 0, read)
                written += read
                val percent = (written * PERCENT / total).toInt()
                if (percent != reported) {
                    reported = percent
                    onProgress(percent)
                }
            }
        }
    }
}

/** The multipart part `file` of `createPhotoUpload`. */
fun photoPart(file: File, onProgress: (Int) -> Unit): MultipartBody.Part =
    MultipartBody.Part.createFormData("file", "photo.jpg", ProgressFileBody(file, onProgress = onProgress))
