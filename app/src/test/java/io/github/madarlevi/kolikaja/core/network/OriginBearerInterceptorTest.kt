// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import io.github.madarlevi.kolikaja.core.auth.Session
import io.github.madarlevi.kolikaja.core.auth.SessionManager
import io.github.madarlevi.kolikaja.core.auth.SessionStorage
import io.github.madarlevi.kolikaja.core.auth.StoredState
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The token goes only to the saved server's origin, for API calls and for image loads alike. */
class OriginBearerInterceptorTest {
    private class MemoryStorage(var stored: StoredState) : SessionStorage {
        override suspend fun load(): StoredState = stored

        override suspend fun save(state: StoredState) {
            stored = state
        }
    }

    private lateinit var home: MockWebServer
    private lateinit var other: MockWebServer

    @Before
    fun start() {
        home = MockWebServer().apply { start() }
        other = MockWebServer().apply { start() }
    }

    @After
    fun stop() {
        home.shutdown()
        other.shutdown()
    }

    private fun origin(server: MockWebServer) = server.url("/").toString().trimEnd('/')

    private fun client(): OkHttpClient =
        OkHttpClient.Builder().addInterceptor(OriginBearerInterceptor { Credentials(origin(home), "secret-token") }).build()

    private fun get(client: OkHttpClient, server: MockWebServer, header: String? = null) {
        server.enqueue(MockResponse().setResponseCode(200))
        val builder = Request.Builder().url(server.url("/api/v1/photos/1/images/thumb"))
        if (header != null) builder.header("Authorization", header)
        client.newCall(builder.build()).execute().close()
    }

    @Test
    fun savedServerGetsTheToken() {
        get(client(), home)
        assertEquals("Bearer secret-token", home.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun anotherPortOnTheSameHostNeverGetsTheToken() {
        get(client(), other)
        assertNull(other.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun existingAuthorizationHeaderIsKept() {
        get(client(), home, header = "Bearer fresh-token")
        assertEquals("Bearer fresh-token", home.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun noSessionMeansNoHeader() {
        val anonymous = OkHttpClient.Builder().addInterceptor(OriginBearerInterceptor { null }).build()
        get(anonymous, home)
        assertNull(home.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun originComparisonUsesSchemeHostAndPort() {
        val server = "https://kolikaja.example.test"
        assertTrue(isServerOrigin("https://kolikaja.example.test/api/v1/x".toHttpUrl(), server))
        assertTrue(isServerOrigin("https://kolikaja.example.test:443/x".toHttpUrl(), server))
        assertFalse(isServerOrigin("http://kolikaja.example.test/x".toHttpUrl(), server))
        assertFalse(isServerOrigin("https://kolikaja.example.test:8443/x".toHttpUrl(), server))
        assertFalse(isServerOrigin("https://images.unsplash.com/x".toHttpUrl(), server))
        assertFalse(isServerOrigin("https://kolikaja.example.test.evil.test/x".toHttpUrl(), server))
        assertFalse(isServerOrigin("https://kolikaja.example.test/x".toHttpUrl(), "not a url"))
    }

    @Test
    fun imageClientOfTheFactoryAddsTheTokenOnlyForTheSavedServer() = runBlocking {
        val storage = MemoryStorage(StoredState(origin(home), Session("access-1", "refresh-1", "user-1", "Teszt", "t@example.test"), null))
        lateinit var factory: ApiFactory
        val manager = SessionManager(storage, ApiTokenRefresher { factory })
        factory = ApiFactory(manager, "test")
        manager.load()
        val images = factory.imageClient()
        get(images, home)
        get(images, other)
        assertEquals("Bearer access-1", home.takeRequest().getHeader("Authorization"))
        assertNull(other.takeRequest().getHeader("Authorization"))
    }
}
