package com.example.indofriendly.data.model

import com.google.gson.annotations.SerializedName

// Matches AuthController::publicUser() (FR-001, FR-002, FR-012)
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    @SerializedName("home_country") val homeCountry: String? = null
)

// Request body for POST /api/v1/auth/login (FR-002)
data class LoginRequest(
    val email: String,
    val password: String
)

// Request body for POST /api/v1/auth/register (FR-001) - never includes role (FR-007)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("home_country") val homeCountry: String
)

// Request body for POST /api/v1/auth/refresh (FR-003)
data class RefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

// Request body for POST /api/v1/auth/logout (FR-006)
data class LogoutRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

// Data object returned by login and refresh (FR-002, FR-003)
data class AuthResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("token_type") val tokenType: String = "Bearer",
    @SerializedName("expires_in") val expiresIn: Int = 900,
    val role: String,
    val user: User
)

// Data wrapper returned by POST /auth/register and GET /me
data class UserData(
    val user: User
)
