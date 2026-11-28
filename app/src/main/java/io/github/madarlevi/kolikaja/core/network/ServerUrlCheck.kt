// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import java.net.URI

/** Outcome of checking a server address typed by the user. */
sealed interface ServerUrlCheck {
    data class Valid(val url: String) : ServerUrlCheck

    data object Invalid : ServerUrlCheck

    data object HttpsRequired : ServerUrlCheck
}

/**
 * Normalizes a server address to `scheme://host[:port][/path]` without a trailing slash.
 * Plain `http://` is accepted only when [allowHttp] is true (debug builds, local testing).
 */
fun checkServerUrl(input: String, allowHttp: Boolean): ServerUrlCheck {
    val trimmed = input.trim().trimEnd('/')
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return ServerUrlCheck.Invalid
    val scheme = uri.scheme?.lowercase()
    val host = uri.host
    val valid = (scheme == "https" || scheme == "http") &&
        !host.isNullOrBlank() &&
        uri.userInfo == null &&
        uri.query == null &&
        uri.fragment == null
    return when {
        !valid -> ServerUrlCheck.Invalid
        scheme == "http" && !allowHttp -> ServerUrlCheck.HttpsRequired
        else -> ServerUrlCheck.Valid("$scheme://${uri.rawAuthority}${uri.rawPath.orEmpty()}")
    }
}

/** Base URL of the versioned API for a normalized server address. */
fun apiBaseUrl(serverUrl: String): String = "$serverUrl/api/v1/"
