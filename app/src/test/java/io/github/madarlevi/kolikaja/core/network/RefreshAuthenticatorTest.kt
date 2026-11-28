// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import io.github.madarlevi.kolikaja.core.auth.Session
import io.github.madarlevi.kolikaja.core.auth.SessionManager
import io.github.madarlevi.kolikaja.core.auth.SessionStorage
import io.github.madarlevi.kolikaja.core.auth.StoredState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/** The real OkHttp stack against a fake KoliKaja server: 401 → one refresh → retry. */
class RefreshAuthenticatorTest {
    private class MemoryStorage(var stored: StoredState) : SessionStorage {
        override suspend fun load(): StoredState = stored

        override suspend fun save(state: StoredState) {
            stored = state
        }
    }

    private lateinit var server: MockWebServer
    private val refreshCalls = AtomicInteger()

    @Volatile private var refreshStatus = 200

    @Before
    fun start() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/api/v1/auth/native/refresh" -> refresh(request)
                "/api/v1/me/dormitories" ->
                    if (request.getHeader("Authorization") == "Bearer access-2") {
                        MockResponse().setResponseCode(200).setBody("""{"data":[]}""")
                    } else {
                        MockResponse().setResponseCode(401).setBody(UNAUTHENTICATED)
                    }
                else -> MockResponse().setResponseCode(404)
            }
        }
        server.start()
    }

    @After
    fun stop() {
        server.shutdown()
    }

    private fun refresh(request: RecordedRequest): MockResponse {
        refreshCalls.incrementAndGet()
        Thread.sleep(REFRESH_DELAY_MS)
        if (refreshStatus != 200) {
            return MockResponse().setResponseCode(refreshStatus).setBody(REVOKED)
        }
        assertTrue(request.body.readUtf8().contains("refresh-1"))
        return MockResponse().setResponseCode(200).setBody(TOKENS)
    }

    private fun setup(): Pair<SessionManager, ApiFactory> {
        val url = server.url("/").toString().trimEnd('/')
        val storage = MemoryStorage(StoredState(url, Session("access-1", "refresh-1", USER_ID, "Teszt", "t@example.test"), null))
        lateinit var factory: ApiFactory
        val manager = SessionManager(storage, ApiTokenRefresher { factory })
        factory = ApiFactory(manager, "test")
        runBlocking { manager.load() }
        return manager to factory
    }

    @Test
    fun parallelUnauthorizedRequestsShareOneRefresh() = runBlocking {
        val (manager, factory) = setup()
        val api = factory.services(checkNotNull(manager.state.value.serverUrl)).me
        val results = List(PARALLEL) { async(Dispatchers.IO) { apiCall { api.listMyDormitories() } } }.awaitAll()
        assertTrue(results.all { it is ApiResult.Ok })
        assertEquals(1, refreshCalls.get())
        assertEquals("refresh-2", manager.state.value.session?.refreshToken)
    }

    @Test
    fun refusedRefreshLogsOut() = runBlocking {
        refreshStatus = 401
        val (manager, factory) = setup()
        val result = apiCall { factory.services(checkNotNull(manager.state.value.serverUrl)).me.listMyDormitories() }
        assertTrue(result is ApiResult.Err && result.error.status == 401)
        assertNull(manager.state.value.session)
    }

    @Test
    fun serverErrorDuringRefreshKeepsTheSession() = runBlocking {
        refreshStatus = 503
        val (manager, factory) = setup()
        apiCall { factory.services(checkNotNull(manager.state.value.serverUrl)).me.listMyDormitories() }
        assertEquals("refresh-1", manager.state.value.session?.refreshToken)
    }

    private companion object {
        const val PARALLEL = 6
        const val REFRESH_DELAY_MS = 200L
        const val USER_ID = "0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b"
        const val UNAUTHENTICATED = """{"error":{"code":"unauthenticated","message":"x","request_id":"r"}}"""
        const val REVOKED = """{"error":{"code":"session_revoked","message":"x","request_id":"r"}}"""
        val TOKENS = """
            {"token_type":"Bearer","access_token":"access-2","access_token_expires_at":"2026-11-28T12:10:00Z",
             "refresh_token":"refresh-2","refresh_token_expires_at":"2026-12-28T12:00:00Z",
             "session":{"id":"0190a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5c","expires_at":"2027-02-26T12:00:00Z"},
             "user":{"id":"$USER_ID","email":"t@example.test","display_name":"Teszt","locale":"hu","avatar":null,
                     "is_global_admin":false,"notification_settings":{"comments":true,"announcements":true},
                     "restriction":null,"created_at":"2026-11-28T12:00:00Z","password_changed_at":null}}
        """.trimIndent()
    }
}
