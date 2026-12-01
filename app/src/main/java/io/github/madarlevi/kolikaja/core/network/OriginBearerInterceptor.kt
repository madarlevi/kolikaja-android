// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/** The saved server and the current access token. */
data class Credentials(val serverUrl: String, val accessToken: String)

/** True when [url] has the same scheme, host and port as the saved [serverUrl]. */
fun isServerOrigin(url: HttpUrl, serverUrl: String): Boolean {
    val server = serverUrl.toHttpUrlOrNull() ?: return false
    return url.scheme == server.scheme && url.host == server.host && url.port == server.port
}

/**
 * Adds the access token, but only to requests for the origin (scheme, host and port) of the saved
 * server; every other host never sees it. A request that already has an Authorization header is left alone.
 */
class OriginBearerInterceptor(private val credentials: () -> Credentials?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val held = credentials()
        if (held == null || request.header("Authorization") != null || !isServerOrigin(request.url, held.serverUrl)) {
            return chain.proceed(request)
        }
        return chain.proceed(request.newBuilder().header("Authorization", "Bearer ${held.accessToken}").build())
    }
}
