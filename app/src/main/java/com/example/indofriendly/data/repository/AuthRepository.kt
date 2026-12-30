package com.example.indofriendly.data.repository

import com.example.indofriendly.data.local.SessionStore
import com.example.indofriendly.data.local.StoredSession
import com.example.indofriendly.data.model.AuthResponse
import com.example.indofriendly.data.model.LoginRequest
import com.example.indofriendly.data.model.LogoutRequest
import com.example.indofriendly.data.model.RegisterRequest
import com.example.indofriendly.data.model.User
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.remote.ApiService
import com.example.indofriendly.data.remote.safeApiCall
import com.example.indofriendly.data.remote.safeEmptyApiCall
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates authentication, session persistence, and profile retrieval (FR-001 to FR-006, FR-012).
 */
class AuthRepository(
    private val apiService: ApiService,
    private val sessionStore: SessionStore,
    private val gson: Gson
) {
    val session: Flow<StoredSession?> = sessionStore.session
    val sessionMessage: StateFlow<String?> = sessionStore.sessionMessage

    fun consumeSessionMessage() {
        sessionStore.consumeSessionMessage()
    }

    /** Public STUDENT registration (FR-001, FR-007). Role is never sent by the client. */
    suspend fun register(
        name: String,
        email: String,
        homeCountry: String,
        password: String
    ): ApiResult<User> {
        val result = safeApiCall(gson) {
            apiService.register(
                RegisterRequest(
                    name = name.trim(),
                    email = email.trim(),
                    password = password,
                    homeCountry = homeCountry.trim()
                )
            )
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.user, result.message)
            is ApiResult.Error -> result
        }
    }

    /** Logs in STUDENT or ADMIN and persists tokens + role in DataStore (FR-002, NFR-008). */
    suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        val result = safeApiCall(gson) {
            apiService.login(LoginRequest(email = email.trim(), password = password))
        }
        if (result is ApiResult.Success) {
            sessionStore.saveSession(
                accessToken = result.data.accessToken,
                refreshToken = result.data.refreshToken,
                role = result.data.role
            )
        }
        return result
    }

    /** Loads the authenticated user's profile from GET /api/v1/me (FR-012). */
    suspend fun getProfile(): ApiResult<User> {
        val result = safeApiCall(gson) { apiService.me() }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.user, result.message)
            is ApiResult.Error -> result
        }
    }

    /**
     * Revokes the refresh token on the server and always clears local tokens,
     * even if the network call fails (FR-006, NFR-008).
     */
    suspend fun logout() {
        val refreshToken = sessionStore.getRefreshToken()
        try {
            if (!refreshToken.isNullOrBlank()) {
                safeEmptyApiCall(gson) { apiService.logout(LogoutRequest(refreshToken)) }
            }
        } finally {
            sessionStore.clearSession()
        }
    }
}
