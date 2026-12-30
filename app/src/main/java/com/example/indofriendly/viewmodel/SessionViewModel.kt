package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed class SessionState {
    data object Loading : SessionState()
    data object Unauthenticated : SessionState()
    data class Authenticated(val role: String) : SessionState()
}

/**
 * Observes persisted session tokens for app-start session restore (FR-005)
 * and redirects to Login when tokens are cleared on logout (FR-006) or expiry (FR-004).
 */
class SessionViewModel(private val authRepository: AuthRepository) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.session
        .map { stored ->
            if (stored != null) SessionState.Authenticated(stored.role)
            else SessionState.Unauthenticated
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionState.Loading
        )

    // Carries "Please log in again" when TokenAuthenticator fails to refresh (FR-004)
    val sessionMessage: StateFlow<String?> = authRepository.sessionMessage

    fun consumeSessionMessage() {
        authRepository.consumeSessionMessage()
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SessionViewModel(authRepository) as T
            }
    }
}
