package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.model.Place
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.GuideRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaceDetailUiState(
    val place: Place? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false
)

/**
 * Loads full place details from GET /api/v1/places/{id} (FR-027)
 * and supports confirmed Admin deletion (FR-030).
 */
class PlaceDetailViewModel(
    private val placeId: Int,
    private val guideRepository: GuideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlaceDetailUiState())
    val uiState: StateFlow<PlaceDetailUiState> = _uiState.asStateFlow()

    fun loadPlace() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = guideRepository.getPlace(placeId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(place = result.data, isLoading = false, errorMessage = null)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun requestDelete() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false, errorMessage = null) }
            when (val result = guideRepository.deletePlace(placeId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isDeleting = false, deleted = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isDeleting = false, errorMessage = result.message) }
                }
            }
        }
    }

    companion object {
        fun factory(placeId: Int, guideRepository: GuideRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PlaceDetailViewModel(placeId, guideRepository) as T
            }
    }
}
