// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** A logged-in native session. Tokens are only ever held in memory or encrypted on disk. */
data class Session(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val displayName: String,
    val email: String
) {
    override fun toString(): String = "Session(userId=$userId)"
}

/** The dormitory the user is looking at. */
data class DormitoryRef(val id: String, val name: String)

/** Everything the app persists between launches. */
data class StoredState(
    val serverUrl: String? = null,
    val session: Session? = null,
    val dormitory: DormitoryRef? = null
)

/** Persistence of [StoredState]; replaced by a fake in unit tests. */
interface SessionStorage {
    suspend fun load(): StoredState

    suspend fun save(state: StoredState)
}

// A corrupt file is replaced by an empty one (the user logs in again) instead of crashing.
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "session",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * DataStore-backed storage. The server address, user ID, display name and selected dormitory
 * are stored as plain preferences (app-private, excluded from backups); access and refresh
 * tokens only as Keystore ciphertext.
 */
class DataStoreSessionStorage(context: Context, private val cipher: TokenCipher) : SessionStorage {
    private val store = context.applicationContext.sessionDataStore

    override suspend fun load(): StoredState {
        val prefs = store.data.first()
        val access = prefs[ACCESS]?.let(cipher::decrypt)
        val refresh = prefs[REFRESH]?.let(cipher::decrypt)
        val userId = prefs[USER_ID]
        val session = if (access != null && refresh != null && userId != null) {
            Session(access, refresh, userId, prefs[DISPLAY_NAME].orEmpty(), prefs[EMAIL].orEmpty())
        } else {
            null
        }
        val dormitoryId = prefs[DORMITORY_ID]
        val dormitory = if (session != null && dormitoryId != null) {
            DormitoryRef(dormitoryId, prefs[DORMITORY_NAME].orEmpty())
        } else {
            null
        }
        return StoredState(prefs[SERVER_URL], session, dormitory)
    }

    override suspend fun save(state: StoredState) {
        store.edit { prefs ->
            prefs.putOrRemove(SERVER_URL, state.serverUrl)
            val session = state.session
            prefs.putOrRemove(ACCESS, session?.accessToken?.let(cipher::encrypt))
            prefs.putOrRemove(REFRESH, session?.refreshToken?.let(cipher::encrypt))
            prefs.putOrRemove(USER_ID, session?.userId)
            prefs.putOrRemove(DISPLAY_NAME, session?.displayName)
            prefs.putOrRemove(EMAIL, session?.email)
            prefs.putOrRemove(DORMITORY_ID, state.dormitory?.id)
            prefs.putOrRemove(DORMITORY_NAME, state.dormitory?.name)
        }
    }

    private fun MutablePreferences.putOrRemove(key: Preferences.Key<String>, value: String?) {
        if (value == null) remove(key) else this[key] = value
    }

    private companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val ACCESS = stringPreferencesKey("access_token_enc")
        val REFRESH = stringPreferencesKey("refresh_token_enc")
        val USER_ID = stringPreferencesKey("user_id")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val DORMITORY_ID = stringPreferencesKey("dormitory_id")
        val DORMITORY_NAME = stringPreferencesKey("dormitory_name")
    }
}
