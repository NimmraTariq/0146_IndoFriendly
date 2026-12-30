package com.example.indofriendly.data.remote

import com.example.indofriendly.data.local.SessionStore
import com.example.indofriendly.data.model.RefreshRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Implements FR-004: when a protected request returns 401, calls POST /auth/refresh once,
 * saves the rotated tokens, and repeats the original request once.
 * If refresh fails, clears stored tokens and triggers "Please log in again".
 */
class TokenAuthenticator(
    private val sessionStore: SessionStore,
    private val refreshApi: AuthRefreshApi
) : Authenticator {

    private companion object {
        const val RETRY_HEADER = "X-Token-Refreshed"
        val SKIP_SUFFIXES = listOf(
            "/health",
            "/auth/register",
            "/auth/login",
            "/auth/refresh",
            "/auth/logout"
        )
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        // Never attempt refresh on login/register/refresh/logout 401s
        if (SKIP_SUFFIXES.any { path.endsWith(it) }) {
            return null
        }

        // FR-004: retry the original request at most ONCE
        if (request.header(RETRY_HEADER) != null) {
            return null
        }

        // Synchronize so concurrent 401 requests don't rotate the same refresh token twice
        synchronized(this) {
            val failedToken = request.header("Authorization")?.removePrefix("Bearer ")?.trim()
            val latestToken = runBlocking { sessionStore.getAccessToken() }

            // Another thread already refreshed while we waited -> just retry with the fresh token
            if (!latestToken.isNullOrBlank() && latestToken != failedToken) {
                return request.newBuilder()
                    .header("Authorization", "Bearer $latestToken")
                    .header(RETRY_HEADER, "true")
                    .build()
            }

            val refreshToken = runBlocking { sessionStore.getRefreshToken() }
            if (refreshToken.isNullOrBlank()) {
                runBlocking { sessionStore.clearSession("Please log in again") }
                return null
            }

            val refreshResponse = try {
                refreshApi.refresh(RefreshRequest(refreshToken)).execute()
            } catch (_: Exception) {
                null
            }

            val newAuth = refreshResponse?.body()?.takeIf {
                refreshResponse.isSuccessful && it.success
            }?.data

            if (newAuth == null) {
                // FR-004: refresh failed -> clear tokens and show "Please log in again"
                runBlocking { sessionStore.clearSession("Please log in again") }
                return null
            }

            // Store rotated access + refresh tokens (FR-003, FR-004)
            runBlocking {
                sessionStore.saveSession(
                    accessToken = newAuth.accessToken,
                    refreshToken = newAuth.refreshToken,
                    role = newAuth.role
                )
            }

            // Repeat the original request once with the new JWT
            return request.newBuilder()
                .header("Authorization", "Bearer ${newAuth.accessToken}")
                .header(RETRY_HEADER, "true")
                .build()
        }
    }
}
