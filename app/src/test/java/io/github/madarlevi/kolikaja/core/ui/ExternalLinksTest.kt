// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalLinksTest {
    @Test
    fun onlyWebLinksWithAHost() {
        assertTrue(isSafeExternalLink("https://github.com/madarlevi/kolikaja", allowHttp = false))
        assertTrue(isSafeExternalLink("http://192.168.1.20:8080/privacy", allowHttp = true))
        assertFalse(isSafeExternalLink("http://example.org/privacy", allowHttp = false))
        val bad = listOf("otherapp://open", "file:///sdcard/x", "intent://x#Intent;end", "javascript:alert(1)", "https://", "not a url")
        for (url in bad) {
            assertFalse(url, isSafeExternalLink(url, allowHttp = true))
        }
    }
}
