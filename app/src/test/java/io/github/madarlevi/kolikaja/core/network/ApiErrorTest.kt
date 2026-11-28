// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiErrorTest {
    @Test
    fun parsesTheErrorEnvelope() {
        val body = """
            {"error":{"code":"validation_failed","message":"Invalid","request_id":"abc123",
             "details":[{"field":"password","reason":"too_short"},{"field":"email","reason":"invalid_format"}]}}
        """.trimIndent()
        val error = parseApiError(422, body)
        assertEquals(ApiError.Kind.HTTP, error.kind)
        assertEquals(422, error.status)
        assertEquals("validation_failed", error.code)
        assertEquals("abc123", error.requestId)
        assertEquals("too_short", error.reasonFor("password"))
        assertEquals("invalid_format", error.reasonFor("email"))
        assertNull(error.reasonFor("display_name"))
    }

    @Test
    fun toleratesBodiesThatAreNotEnvelopes() {
        for (body in listOf(null, "", "<html>bad gateway</html>", "[]", """{"error":"x"}""")) {
            val error = parseApiError(502, body)
            assertEquals(ApiError.Kind.HTTP, error.kind)
            assertEquals(502, error.status)
            assertNull(error.code)
        }
    }
}
