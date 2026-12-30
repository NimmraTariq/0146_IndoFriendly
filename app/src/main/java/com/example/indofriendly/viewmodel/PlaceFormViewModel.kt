package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.model.Category
import com.example.indofriendly.data.model.PlaceRequest
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.GuideRepository
import com.example.indofriendly.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaceFormUiState(
    val isEditMode: Boolean = false,
    val categories: List<Category> = emptyList(),
    val isLoadingInitial: Boolean = true,
    val loadError: String? = null,
    // Required fields (FR-028)
    val name: String = "",
    val categoryId: Int? = null,
    val address: String = "",
    val area: String = "",
    val description: String = "",
    val priceLevel: String = "BUDGET",
    // Optional fields (FR-028)
    val countryOrCuisine: String = "",
    val tasteTag: String = "",
    val openingHours: String = "",
    val contactInfo: String = "",
    // Field-level errors (FR-028, FR-029, NFR-014)
    val nameError: String? = null,
    val categoryError: String? = null,
    val addressError: String? = null,
    val areaError: String? = null,
    val descriptionError: String? = null,
    val priceLevelError: String? = null,
    val countryError: String? = null,
    val tasteTagError: String? = null,
    val openingHoursError: String? = null,
    val contactInfoError: String? = null,
    // Submit state
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val saved: Boolean = false
)

/**
 * ADMIN-only Place Form ViewModel for adding (FR-028) and editing (FR-029) places.
 */
class PlaceFormViewModel(
    private val placeId: Int?,
    private val guideRepository: GuideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlaceFormUiState(isEditMode = placeId != null))
    val uiState: StateFlow<PlaceFormUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInitial = true, loadError = null) }
            val catResult = guideRepository.getCategories()
            if (catResult is ApiResult.Error) {
                _uiState.update { it.copy(isLoadingInitial = false, loadError = catResult.message) }
                return@launch
            }
            val categories = (catResult as ApiResult.Success).data

            if (placeId == null) {
                _uiState.update {
                    it.copy(
                        categories = categories,
                        categoryId = it.categoryId ?: categories.firstOrNull()?.id,
                        isLoadingInitial = false,
                        loadError = null
                    )
                }
            } else {
                when (val placeResult = guideRepository.getPlace(placeId)) {
                    is ApiResult.Success -> {
                        val p = placeResult.data
                        _uiState.update {
                            it.copy(
                                categories = categories,
                                name = p.name,
                                categoryId = p.categoryId,
                                address = p.address,
                                area = p.area,
                                description = p.description,
                                priceLevel = p.priceLevel,
                                countryOrCuisine = p.countryOrCuisine.orEmpty(),
                                tasteTag = p.tasteTag.orEmpty(),
                                openingHours = p.openingHours.orEmpty(),
                                contactInfo = p.contactInfo.orEmpty(),
                                isLoadingInitial = false,
                                loadError = null
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        _uiState.update {
                            it.copy(
                                categories = categories,
                                isLoadingInitial = false,
                                loadError = placeResult.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, nameError = null, submitError = null) }
    fun onCategoryChange(id: Int) = _uiState.update { it.copy(categoryId = id, categoryError = null, submitError = null) }
    fun onAddressChange(v: String) = _uiState.update { it.copy(address = v, addressError = null, submitError = null) }
    fun onAreaChange(v: String) = _uiState.update { it.copy(area = v, areaError = null, submitError = null) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v, descriptionError = null, submitError = null) }
    fun onPriceLevelChange(v: String) = _uiState.update { it.copy(priceLevel = v, priceLevelError = null, submitError = null) }
    fun onCountryChange(v: String) = _uiState.update { it.copy(countryOrCuisine = v, countryError = null, submitError = null) }
    fun onTasteTagChange(v: String) = _uiState.update { it.copy(tasteTag = v, tasteTagError = null, submitError = null) }
    fun onOpeningHoursChange(v: String) = _uiState.update { it.copy(openingHours = v, openingHoursError = null, submitError = null) }
    fun onContactInfoChange(v: String) = _uiState.update { it.copy(contactInfo = v, contactInfoError = null, submitError = null) }

    /** Validates all FR-028 rules locally and submits POST /places or PATCH /places/{id}. */
    fun submit() {
        val s = _uiState.value
        if (s.isSubmitting) return

        val nameErr = Validators.placeName(s.name)
        val catErr = if (s.categoryId == null) "Choose an existing category" else null
        val addrErr = Validators.placeAddress(s.address)
        val areaErr = Validators.placeArea(s.area)
        val descErr = Validators.placeDescription(s.description)
        val priceErr = if (s.priceLevel !in listOf("BUDGET", "MODERATE", "PREMIUM")) {
            "Use BUDGET, MODERATE or PREMIUM"
        } else null
        val countryErr = Validators.optionalMaxLength(s.countryOrCuisine, 80)
        val tasteErr = Validators.optionalMaxLength(s.tasteTag, 50)
        val hoursErr = Validators.optionalMaxLength(s.openingHours, 100)
        val contactErr = Validators.optionalMaxLength(s.contactInfo, 100)

        val anyError = listOf(
            nameErr, catErr, addrErr, areaErr, descErr,
            priceErr, countryErr, tasteErr, hoursErr, contactErr
        ).any { it != null }

        if (anyError) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    categoryError = catErr,
                    addressError = addrErr,
                    areaError = areaErr,
                    descriptionError = descErr,
                    priceLevelError = priceErr,
                    countryError = countryErr,
                    tasteTagError = tasteErr,
                    openingHoursError = hoursErr,
                    contactInfoError = contactErr,
                    submitError = null
                )
            }
            return
        }

        val request = PlaceRequest(
            name = s.name.trim(),
            categoryId = s.categoryId!!,
            address = s.address.trim(),
            area = s.area.trim(),
            description = s.description.trim(),
            priceLevel = s.priceLevel,
            countryOrCuisine = s.countryOrCuisine.trim().takeIf { it.isNotEmpty() },
            tasteTag = s.tasteTag.trim().takeIf { it.isNotEmpty() },
            openingHours = s.openingHours.trim().takeIf { it.isNotEmpty() },
            contactInfo = s.contactInfo.trim().takeIf { it.isNotEmpty() }
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null) }
            val result = if (placeId == null) {
                guideRepository.createPlace(request)
            } else {
                guideRepository.updatePlace(placeId, request)
            }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, saved = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            nameError = result.fieldErrors["name"],
                            categoryError = result.fieldErrors["category_id"],
                            addressError = result.fieldErrors["address"],
                            areaError = result.fieldErrors["area"],
                            descriptionError = result.fieldErrors["description"],
                            priceLevelError = result.fieldErrors["price_level"],
                            countryError = result.fieldErrors["country_or_cuisine"],
                            tasteTagError = result.fieldErrors["taste_tag"],
                            openingHoursError = result.fieldErrors["opening_hours"],
                            contactInfoError = result.fieldErrors["contact_info"],
                            submitError = result.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(placeId: Int?, guideRepository: GuideRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PlaceFormViewModel(placeId, guideRepository) as T
            }
    }
}
