package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.model.Category
import com.example.indofriendly.data.model.Place
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.GuideRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GuideUiState(
    val categories: List<Category> = emptyList(),
    val places: List<Place> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryId: Int? = null,
    val selectedPriceLevel: String? = null, // null = All, BUDGET, MODERATE, PREMIUM
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val placeToDelete: Place? = null,
    val isDeleting: Boolean = false,
    val actionError: String? = null
)

/**
 * Manages Local Guide browsing, search/category/price AND filtering (FR-024 to FR-026),
 * and Admin place deletion with confirmation (FR-030).
 */
class GuideViewModel(private val guideRepository: GuideRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GuideUiState())
    val uiState: StateFlow<GuideUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    /** Refreshes both categories (so place_count stays current) and places. */
    fun loadAll() {
        searchJob?.cancel()
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, actionError = null) }
            val catResult = guideRepository.getCategories()
            val placeResult = guideRepository.getPlaces(
                query = state.searchQuery,
                categoryId = state.selectedCategoryId,
                priceLevel = state.selectedPriceLevel
            )
            val categories = (catResult as? ApiResult.Success)?.data ?: _uiState.value.categories
            when (placeResult) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            categories = categories,
                            places = placeResult.data,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            categories = categories,
                            isLoading = false,
                            errorMessage = placeResult.message
                        )
                    }
                }
            }
        }
    }

    fun loadPlaces() {
        searchJob?.cancel()
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = guideRepository.getPlaces(
                query = state.searchQuery,
                categoryId = state.selectedCategoryId,
                priceLevel = state.selectedPriceLevel
            )) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(places = result.data, isLoading = false, errorMessage = null)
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

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, actionError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadPlaces()
        }
    }

    fun onCategorySelected(categoryId: Int?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, actionError = null) }
        loadPlaces()
    }

    fun onPriceLevelSelected(priceLevel: String?) {
        _uiState.update { it.copy(selectedPriceLevel = priceLevel, actionError = null) }
        loadPlaces()
    }

    // ---------- Admin delete confirmation flow (FR-030) ----------
    fun requestDelete(place: Place) {
        _uiState.update { it.copy(placeToDelete = place, actionError = null) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(placeToDelete = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.placeToDelete ?: return
        if (_uiState.value.isDeleting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, placeToDelete = null, actionError = null) }
            when (val result = guideRepository.deletePlace(target.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isDeleting = false) }
                    loadAll() // Refresh places and category place_count
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isDeleting = false, actionError = result.message)
                    }
                }
            }
        }
    }

    companion object {
        fun factory(guideRepository: GuideRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GuideViewModel(guideRepository) as T
            }
    }
}
