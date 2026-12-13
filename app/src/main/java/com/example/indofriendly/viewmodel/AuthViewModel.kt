package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import com.example.indofriendly.util.Validators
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

    fun onFullNameChange(value: String) =
        _uiState.update { it.copy(fullName = value, fullNameError = null, message = null) }

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, message = null) }

    fun onHomeCountryChange(value: String) =
        _uiState.update { it.copy(homeCountry = value, homeCountryError = null, message = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, message = null) }

    fun onConfirmPasswordChange(value: String) =
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, message = null) }

    fun submitLogin() {
        val s = _uiState.value
        val emailError = Validators.email(s.email)
        val passwordError = if (s.password.isEmpty()) "Password is required" else null
        val valid = emailError == null && passwordError == null
        _uiState.update {
            it.copy(
                emailError = emailError,
                passwordError = passwordError,
                message = if (valid) "Form is valid. Server login will be connected next." else null
            )
        }
    }

    fun submitRegister() {
        val s = _uiState.value
        val nameError = Validators.name(s.fullName)
        val emailError = Validators.email(s.email)
        val countryError = Validators.homeCountry(s.homeCountry)
        val passwordError = Validators.password(s.password)
        val confirmError = Validators.confirmPassword(s.password, s.confirmPassword)
        val valid = listOf(nameError, emailError, countryError, passwordError, confirmError).all { it == null }
        _uiState.update {
            it.copy(
                fullNameError = nameError,
                emailError = emailError,
                homeCountryError = countryError,
                passwordError = passwordError,
                confirmPasswordError = confirmError,
                message = if (valid) "Form is valid. Server registration will be connected next." else null
            )
        }
    }
}