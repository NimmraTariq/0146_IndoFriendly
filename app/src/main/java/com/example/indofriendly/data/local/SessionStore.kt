package com.example.indofriendly.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// App-private DataStore file (SRS 4.3, NFR-008)
private val Context.sessionDataStore by preferencesDataStore(name = "indofriendly_session")

/** Represents a persisted login session read on app start (FR-005). */
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val role: String
)

/**
 * Stores access token, refresh token, and user role in app-private DataStore (NFR-008).
 * Also holds an optional one-time message (e.g. "Please log in again" on FR-004 expiry).
 */
class SessionStore(private val context: Context) {

    private companion object {
        val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val KEY_ROLE = stringPreferencesKey("role")
    }

    // Emits StoredSession when tokens exist, or null when logged out / cleared
    val session: Flow<StoredSession?> = context.sessionDataStore.data.map { prefs ->
        val access = prefs[KEY_ACCESS_TOKEN]
        val refresh = prefs[KEY_REFRESH_TOKEN]
        val role = prefs[KEY_ROLE]
        if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && !role.isNullOrBlank()) {
            StoredSession(access, refresh, role)
        } else {
            null
        }
    }

    // Used to pass "Please log in again" to LoginScreen when silent refresh fails (FR-004)
    private val _sessionMessage = MutableStateFlow<String?>(null)
    val sessionMessage: StateFlow<String?> = _sessionMessage.asStateFlow()

    suspend fun saveSession(accessToken: String, refreshToken: String, role: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_ROLE] = role
        }
        _sessionMessage.value = null
    }

    suspend fun getAccessToken(): String? =
        context.sessionDataStore.data.first()[KEY_ACCESS_TOKEN]

    suspend fun getRefreshToken(): String? =
        context.sessionDataStore.data.first()[KEY_REFRESH_TOKEN]

    /** Clears all stored tokens on logout (FR-006) or expired session (FR-004, NFR-008). */
    suspend fun clearSession(message: String? = null) {
        context.sessionDataStore.edit { it.clear() }
        if (message != null) {
            _sessionMessage.value = message
        }
    }

    fun consumeSessionMessage() {
        _sessionMessage.value = null
    }
}
