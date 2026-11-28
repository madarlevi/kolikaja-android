// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.ui.platform.UriHandler
import java.net.URI

/**
 * Whether a link from the server may be opened: only https (http in debug builds) with a
 * host, so a server cannot trigger other apps' deep links or file URIs.
 */
fun isSafeExternalLink(url: String, allowHttp: Boolean): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase()
    val schemeAllowed = scheme == "https" || (allowHttp && scheme == "http")
    return schemeAllowed && !uri.host.isNullOrBlank()
}

/** Opens [url] in the browser when [isSafeExternalLink] allows it; failures are ignored. */
fun openExternalLink(handler: UriHandler, url: String, allowHttp: Boolean) {
    if (isSafeExternalLink(url, allowHttp)) {
        runCatching { handler.openUri(url) }
    }
}
