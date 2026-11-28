// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import org.junit.Assert.assertEquals
import org.junit.Test

class ServerUrlTest {
    @Test
    fun normalizesValidAddresses() {
        assertEquals(
            ServerUrlCheck.Valid("https://kolikaja.example.org"),
            checkServerUrl("  https://kolikaja.example.org/ ", false)
        )
        assertEquals(
            ServerUrlCheck.Valid("https://host.example:8443/kolikaja"),
            checkServerUrl("https://host.example:8443/kolikaja/", false)
        )
        assertEquals(ServerUrlCheck.Valid("http://10.0.2.2:8080"), checkServerUrl("http://10.0.2.2:8080", true))
        assertEquals("https://kolikaja.example.org/api/v1/", apiBaseUrl("https://kolikaja.example.org"))
    }

    @Test
    fun rejectsInvalidAddresses() {
        val invalid = listOf(
            "",
            "kolikaja.example.org",
            "ftp://example.org",
            "https://",
            "https://user:pw@example.org",
            "https://example.org/?q=1",
            "https://exa mple.org"
        )
        for (bad in invalid) {
            assertEquals(bad, ServerUrlCheck.Invalid, checkServerUrl(bad, true))
        }
    }

    @Test
    fun plainHttpOnlyWhenAllowed() {
        assertEquals(ServerUrlCheck.HttpsRequired, checkServerUrl("http://192.168.1.20:8080", false))
    }
}
