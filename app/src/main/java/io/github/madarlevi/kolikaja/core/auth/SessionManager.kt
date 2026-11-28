// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** App-wide state derived from storage. */
data class AppState(
    val loaded: Boolean = false,
    val serverUrl: String? = null,
    val session: Session? = null,
    val dormitory: DormitoryRef? = null
)

/** Result of exchanging a refresh token. */
sealed interface RefreshOutcome {
    data class Success(val session: Session) : RefreshOutcome

    /** The server refused the refresh token (expired, revoked or reused): log out. */
    data object Rejected : RefreshOutcome

    /** Network or server problem: keep the session and try again later. */
    data object Failed : RefreshOutcome
}

/** Exchanges a refresh token for new tokens (rotation, docs/ARCHITECTURE.md §4.3 of the API). */
fun interface TokenRefresher {
    suspend fun refresh(serverUrl: String, refreshToken: String): RefreshOutcome
}

/**
 * Owns the session.
 * - Refreshes run one at a time: concurrent requests that fail with 401 wait for the running
 *   refresh and reuse its result, so a rotated refresh token is never sent twice (a second use
 *   revokes the whole session on the server).
 * - A refresh result is applied only when server and session did not change while it ran
 *   (logout, server change or another login win).
 * - A session is stored only for the server the login went to.
 * - State is written to disk before it is published, so memory never holds a token that a
 *   restart would lose.
 */
class SessionManager(
    private val storage: SessionStorage,
    private val refresher: TokenRefresher,
    private val nanoTime: () -> Long = System::nanoTime
) {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState.asStateFlow()
    private val refreshMutex = Mutex()
    private val writeMutex = Mutex()

    /** Refresh token whose last refresh failed, and when; guarded by [refreshMutex]. */
    private var lastFailure: Pair<String, Long>? = null

    suspend fun load() {
        val stored = storage.load()
        mutableState.value = AppState(true, stored.serverUrl, stored.session, stored.dormitory)
    }

    val accessToken: String? get() = state.value.session?.accessToken

    suspend fun setServer(url: String) {
        persistIf({ true }) { AppState(true, url, null, null) }
    }

    /**
     * Stores a session obtained from [fromServer]. Returns false (and stores nothing) when the
     * saved server is no longer the one the login went to.
     */
    suspend fun startSession(session: Session, fromServer: String): Boolean =
        persistIf({ it.serverUrl == fromServer }) { it.copy(session = session, dormitory = null) }

    suspend fun selectDormitory(dormitory: DormitoryRef?) {
        persistIf({ it.session != null }) { it.copy(dormitory = dormitory) }
    }

    /** Forgets the session locally (the caller revokes it on the server when possible). */
    suspend fun endSession() {
        persistIf({ true }) { it.copy(session = null, dormitory = null) }
    }

    /** Forgets the server and everything that belongs to it. */
    suspend fun forgetServer() {
        persistIf({ true }) { AppState(true, null, null, null) }
    }

    /**
     * Called when a request with [failedAccessToken] was answered with 401. Returns the access
     * token to retry with, or null when the request should fail.
     */
    suspend fun refreshAfterUnauthorized(failedAccessToken: String): String? = refreshMutex.withLock {
        val current = state.value
        val session = current.session ?: return null
        val server = current.serverUrl ?: return null
        if (session.accessToken != failedAccessToken) {
            return session.accessToken
        }
        val failure = lastFailure
        if (failure != null && failure.first == session.refreshToken && nanoTime() - failure.second < RETRY_AFTER_NANOS) {
            // The same refresh just failed; retrying at once could reuse a token the server
            // already rotated (lost response), which would revoke the session.
            return null
        }
        val unchanged: (AppState) -> Boolean = { it.serverUrl == server && it.session?.refreshToken == session.refreshToken }
        when (val outcome = refresher.refresh(server, session.refreshToken)) {
            is RefreshOutcome.Success -> {
                lastFailure = null
                if (persistIf(unchanged) { it.copy(session = outcome.session) }) outcome.session.accessToken else null
            }
            RefreshOutcome.Rejected -> {
                persistIf(unchanged) { it.copy(session = null, dormitory = null) }
                null
            }
            RefreshOutcome.Failed -> {
                lastFailure = session.refreshToken to nanoTime()
                null
            }
        }
    }

    private suspend fun persistIf(condition: (AppState) -> Boolean, change: (AppState) -> AppState): Boolean =
        writeMutex.withLock {
            val current = mutableState.value
            if (!condition(current)) return@withLock false
            val next = change(current).copy(loaded = true)
            storage.save(StoredState(next.serverUrl, next.session, next.dormitory))
            mutableState.value = next
            true
        }

    private companion object {
        const val RETRY_AFTER_NANOS = 10_000_000_000L
    }
}
