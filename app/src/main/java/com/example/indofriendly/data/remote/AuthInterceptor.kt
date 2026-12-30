package com.example.indofriendly.data.remote

import com.example.indofriendly.data.local.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches Authorization: Bearer <JWT> to every protected endpoint (FR-008).
 * Skips /health and the four /auth endpoints.
 */
class AuthInterceptor(private val sessionStore: SessionStore) : Interceptor {

    private companion object {
        val PUBLIC_SUFFIXES = listOf(
            "/health",
            "/auth/register",
            "/auth/login",
            "/auth/refresh",
            "/auth/logout"
        )
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath

        // Do not attach Bearer token to public endpoints or if already set
        if (original.header("Authorization") != null ||
            PUBLIC_SUFFIXES.any { path.endsWith(it) }
        ) {
            return chain.proceed(original)
        }

        // Safe here because OkHttp interceptors always run on background threads
        val token = runBlocking { sessionStore.getAccessToken() }
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}
