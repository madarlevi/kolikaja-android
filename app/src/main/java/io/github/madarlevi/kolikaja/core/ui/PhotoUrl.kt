// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import io.github.madarlevi.kolikaja.core.network.isServerOrigin
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The absolute URL of a user photo image. The server gives paths (`PhotoUrls`, URI references); they are
 * resolved against the saved server and accepted only when the result stays on that server's origin, so a
 * misbehaving response cannot make the app fetch (and authenticate against) another host.
 */
fun resolvePhotoUrl(serverUrl: String?, reference: String): String? {
    val server = serverUrl ?: return null
    val base = server.toHttpUrlOrNull() ?: return null
    val resolved = base.resolve(reference) ?: return null
    return if (isServerOrigin(resolved, server)) resolved.toString() else null
}
