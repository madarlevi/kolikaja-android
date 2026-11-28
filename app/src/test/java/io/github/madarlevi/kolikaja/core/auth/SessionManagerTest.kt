// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SessionManagerTest {
    private class MemoryStorage(var stored: StoredState) : SessionStorage {
        override suspend fun load(): StoredState = stored

        override suspend fun save(state: StoredState) {
            stored = state
        }
    }

    private val session = Session("access-1", "refresh-1", "user", "Teszt Elek", "t@example.test")

    @Test
    fun concurrentRefreshesSendTheRefreshTokenOnce() = runTest {
        val calls = AtomicInteger()
        val gate = CompletableDeferred<Unit>()
        val refresher = TokenRefresher { _, token ->
            calls.incrementAndGet()
            gate.await()
            RefreshOutcome.Success(session.copy(accessToken = "access-2", refreshToken = token + "-rotated"))
        }
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val manager = SessionManager(storage, refresher)
        manager.load()
        val results = List(5) { async { manager.refreshAfterUnauthorized("access-1") } }
        gate.complete(Unit)
        assertEquals(List(5) { "access-2" }, results.awaitAll())
        assertEquals(1, calls.get())
        assertEquals("refresh-1-rotated", storage.stored.session?.refreshToken)
    }

    @Test
    fun rejectedRefreshEndsTheSession() = runTest {
        val storage = MemoryStorage(StoredState("https://k.example", session, DormitoryRef("d", "Dorm")))
        val manager = SessionManager(storage, TokenRefresher { _, _ -> RefreshOutcome.Rejected })
        manager.load()
        assertNull(manager.refreshAfterUnauthorized("access-1"))
        assertNull(manager.state.value.session)
        assertNull(storage.stored.session)
        assertNull(storage.stored.dormitory)
        assertEquals("https://k.example", storage.stored.serverUrl)
    }

    @Test
    fun networkFailureKeepsTheSession() = runTest {
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val manager = SessionManager(storage, TokenRefresher { _, _ -> RefreshOutcome.Failed })
        manager.load()
        assertNull(manager.refreshAfterUnauthorized("access-1"))
        assertEquals(session, manager.state.value.session)
    }

    @Test
    fun staleTokenReusesTheNewOneWithoutRefreshing() = runTest {
        val calls = AtomicInteger()
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val refresher = TokenRefresher { _, _ ->
            calls.incrementAndGet()
            RefreshOutcome.Failed
        }
        val manager = SessionManager(storage, refresher)
        manager.load()
        assertEquals("access-1", manager.refreshAfterUnauthorized("access-0"))
        assertEquals(0, calls.get())
    }

    @Test
    fun sessionToStringHidesTokens() {
        val text = session.toString()
        assertFalse(text.contains("access-1") || text.contains("refresh-1"))
    }

    @Test
    fun sessionForAnotherServerIsDiscarded() = runTest {
        val storage = MemoryStorage(StoredState("https://b.example", null, null))
        val manager = SessionManager(storage, TokenRefresher { _, _ -> RefreshOutcome.Failed })
        manager.load()
        assertFalse(manager.startSession(session, "https://a.example"))
        assertNull(manager.state.value.session)
        assertTrue(manager.startSession(session, "https://b.example"))
        assertEquals(session, storage.stored.session)
    }

    @Test
    fun lateRefreshDoesNotRestoreALoggedOutSession() = runTest {
        val gate = CompletableDeferred<Unit>()
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val refresher = TokenRefresher { _, _ ->
            gate.await()
            RefreshOutcome.Success(session.copy(accessToken = "access-2", refreshToken = "refresh-2"))
        }
        val manager = SessionManager(storage, refresher)
        manager.load()
        val pending = async { manager.refreshAfterUnauthorized("access-1") }
        testScheduler.runCurrent()
        manager.endSession()
        gate.complete(Unit)
        assertNull(pending.await())
        assertNull(manager.state.value.session)
        assertNull(storage.stored.session)
    }

    @Test
    fun lateRejectionDoesNotEndANewerSession() = runTest {
        val gate = CompletableDeferred<Unit>()
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val refresher = TokenRefresher { _, _ ->
            gate.await()
            RefreshOutcome.Rejected
        }
        val manager = SessionManager(storage, refresher)
        manager.load()
        val pending = async { manager.refreshAfterUnauthorized("access-1") }
        testScheduler.runCurrent()
        val newer = session.copy(accessToken = "access-b", refreshToken = "refresh-b", userId = "user-b")
        assertTrue(manager.startSession(newer, "https://k.example"))
        gate.complete(Unit)
        assertNull(pending.await())
        assertEquals(newer, manager.state.value.session)
    }

    @Test
    fun failedRefreshIsNotRetriedAtOnce() = runTest {
        val calls = AtomicInteger()
        var now = 0L
        val storage = MemoryStorage(StoredState("https://k.example", session, null))
        val refresher = TokenRefresher { _, _ ->
            calls.incrementAndGet()
            RefreshOutcome.Failed
        }
        val manager = SessionManager(storage, refresher) { now }
        manager.load()
        assertNull(manager.refreshAfterUnauthorized("access-1"))
        assertNull(manager.refreshAfterUnauthorized("access-1"))
        assertEquals(1, calls.get())
        now += 11_000_000_000L
        assertNull(manager.refreshAfterUnauthorized("access-1"))
        assertEquals(2, calls.get())
    }
}
