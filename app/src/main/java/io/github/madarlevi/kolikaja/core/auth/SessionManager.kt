// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
 * Owns the session. Refreshes run one at a time: concurrent requests that fail with 401 wait
 * for the running refresh and reuse its result, so a rotated refresh token is never sent twice
 * (a second use would revoke the whole session on the server).
 */
class SessionManager(private val storage: SessionStorage, private val refresher: TokenRefresher) {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState.asStateFlow()
    private val refreshMutex = Mutex()
    private val writeMutex = Mutex()

    suspend fun load() {
        val stored = storage.load()
        mutableState.value = AppState(true, stored.serverUrl, stored.session, stored.dormitory)
    }

    val accessToken: String? get() = state.value.session?.accessToken

    suspend fun setServer(url: String) = persist { AppState(true, url, null, null) }

    suspend fun startSession(session: Session) = persist { it.copy(session = session, dormitory = null) }

    suspend fun selectDormitory(dormitory: DormitoryRef?) = persist { it.copy(dormitory = dormitory) }

    /** Forgets the session locally (the caller revokes it on the server first when possible). */
    suspend fun endSession() = persist { it.copy(session = null, dormitory = null) }

    /** Forgets the server and everything that belongs to it. */
    suspend fun forgetServer() = persist { AppState(true, null, null, null) }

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
        when (val outcome = refresher.refresh(server, session.refreshToken)) {
            is RefreshOutcome.Success -> {
                persist { it.copy(session = outcome.session) }
                outcome.session.accessToken
            }
            RefreshOutcome.Rejected -> {
                endSession()
                null
            }
            RefreshOutcome.Failed -> null
        }
    }

    private suspend fun persist(change: (AppState) -> AppState) {
        writeMutex.withLock {
            mutableState.update { change(it).copy(loaded = true) }
            val next = mutableState.value
            storage.save(StoredState(next.serverUrl, next.session, next.dormitory))
        }
    }
}
