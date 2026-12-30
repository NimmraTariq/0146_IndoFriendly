package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.AuthRepository
import com.example.indofriendly.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val registerSuccess: Boolean = false
)

/**
 * Handles Login (FR-002) and Student Registration (FR-001) state and API calls (NFR-013).
 */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) =
        _uiState.update { it.copy(fullName = value, fullNameError = null, errorMessage = null) }

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null, infoMessage = null) }

    fun onHomeCountryChange(value: String) =
        _uiState.update { it.copy(homeCountry = value, homeCountryError = null, errorMessage = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null, infoMessage = null) }

    fun onConfirmPasswordChange(value: String) =
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, errorMessage = null) }

    fun showInfoMessage(message: String) {
        _uiState.update { it.copy(infoMessage = message, errorMessage = null) }
    }

    fun clearRegisterSuccess() {
        _uiState.update { it.copy(registerSuccess = false) }
    }

    /** Validates and submits POST /api/v1/auth/login (FR-002). */
    fun submitLogin() {
        val s = _uiState.value
        if (s.isLoading) return

        val emailError = Validators.email(s.email)
        val passwordError = if (s.password.isEmpty()) "Password is required" else null
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    emailError = null,
                    passwordError = null,
                    errorMessage = null,
                    infoMessage = null
                )
            }
            when (val result = authRepository.login(s.email, s.password)) {
                is ApiResult.Success -> {
                    // SessionStore update triggers SessionViewModel -> AppNavHost switches to Main graph
                    _uiState.update { it.copy(isLoading = false, password = "") }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            emailError = result.fieldErrors["email"],
                            passwordError = result.fieldErrors["password"],
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    /** Validates and submits POST /api/v1/auth/register (FR-001, FR-007). */
    fun submitRegister() {
        val s = _uiState.value
        if (s.isLoading) return

        val nameError = Validators.name(s.fullName)
        val emailError = Validators.email(s.email)
        val countryError = Validators.homeCountry(s.homeCountry)
        val passwordError = Validators.password(s.password)
        val confirmError = Validators.confirmPassword(s.password, s.confirmPassword)
        if (listOf(nameError, emailError, countryError, passwordError, confirmError).any { it != null }) {
            _uiState.update {
                it.copy(
                    fullNameError = nameError,
                    emailError = emailError,
                    homeCountryError = countryError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    fullNameError = null,
                    emailError = null,
                    homeCountryError = null,
                    passwordError = null,
                    confirmPasswordError = null,
                    errorMessage = null
                )
            }
            when (val result = authRepository.register(s.fullName, s.email, s.homeCountry, s.password)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        AuthUiState(registerSuccess = true)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            fullNameError = result.fieldErrors["name"],
                            emailError = result.fieldErrors["email"]
                                ?: if (result.code == 409) result.message else null,
                            homeCountryError = result.fieldErrors["home_country"],
                            passwordError = result.fieldErrors["password"],
                            errorMessage = if (result.code == 409) null else result.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AuthViewModel(authRepository) as T
            }
    }
}
