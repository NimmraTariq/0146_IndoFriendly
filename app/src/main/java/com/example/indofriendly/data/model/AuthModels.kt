
package com.example.indofriendly.data.model

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val homeCountry: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val homeCountry: String
)

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: User
)
