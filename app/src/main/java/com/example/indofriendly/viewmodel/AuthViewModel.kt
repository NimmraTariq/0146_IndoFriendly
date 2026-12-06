
package com.example.indofriendly.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val fullName: String = "",
    val email: String = "",
    val homeCountry: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val homeCountryError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val message: String? = null
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.update {
            it.copy(
                fullName = value,
                fullNameError = null,
                message = null
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                emailError = null,
                message = null
            )
        }
    }

    fun onHomeCountryChange(value: String) {
        _uiState.update {
            it.copy(
                homeCountry = value,
                homeCountryError = null,
                message = null
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                confirmPasswordError = null,
                message = null
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                message = null
            )
        }
    }

    fun submitLogin() {
        val state = _uiState.value
        val emailError = validateEmail(state.email)
        val passwordError =
            if (state.password.isBlank()) "Password is required" else null

        val valid = emailError == null && passwordError == null

        _uiState.update {
            it.copy(
                emailError = emailError,
                passwordError = passwordError,
                message = if (valid) {
                    "Form is valid. Server login is not connected yet."
                } else {
                    null
                }
            )
        }
    }

    fun submitRegister() {
        val state = _uiState.value

        val nameError = when {
            state.fullName.isBlank() -> "Full name is required"
            state.fullName.trim().length < 3 ->
                "Enter at least 3 characters"
            state.fullName.trim().length > 100 ->
                "Name must not exceed 100 characters"
            else -> null
        }

        val emailError = validateEmail(state.email)

        val countryError = when {
            state.homeCountry.isBlank() -> "Home country is required"
            state.homeCountry.trim().length > 80 ->
                "Country must not exceed 80 characters"
            else -> null
        }

        val passwordError = when {
            state.password.isBlank() -> "Password is required"
            state.password.length < 8 ->
                "Password must be at least 8 characters"
            else -> null
        }

        val confirmError = when {
            state.confirmPassword.isBlank() ->
                "Please confirm your password"
            state.confirmPassword != state.password ->
                "Passwords do not match"
            else -> null
        }

        val valid = listOf(
            nameError,
            emailError,
            countryError,
            passwordError,
            confirmError
        ).all { it == null }

        _uiState.update {
            it.copy(
                fullNameError = nameError,
                emailError = emailError,
                homeCountryError = countryError,
                passwordError = passwordError,
                confirmPasswordError = confirmError,
                message = if (valid) {
                    "Form is valid. Server registration is not connected yet."
                } else {
                    null
                }
            )
        }
    }

    private fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Email is required"
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
            "Enter a valid email address"
        email.trim().length > 191 ->
            "Email must not exceed 191 characters"
        else -> null
    }
}
