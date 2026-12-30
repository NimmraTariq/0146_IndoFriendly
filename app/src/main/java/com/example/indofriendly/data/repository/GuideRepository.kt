package com.example.indofriendly.data.repository

import com.example.indofriendly.data.model.Category
import com.example.indofriendly.data.model.Place
import com.example.indofriendly.data.model.PlaceRequest
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.remote.ApiService
import com.example.indofriendly.data.remote.safeApiCall
import com.example.indofriendly.data.remote.safeEmptyApiCall
import com.google.gson.Gson

/**
 * Coordinates Local Guide categories (read-only) and places CRUDS (FR-024 to FR-030).
 */
class GuideRepository(
    private val apiService: ApiService,
    private val gson: Gson
) {
    /** GET /api/v1/categories — 5 seeded categories with live place_count (FR-024). */
    suspend fun getCategories(): ApiResult<List<Category>> {
        val result = safeApiCall(gson) { apiService.getCategories() }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.categories, result.message)
            is ApiResult.Error -> result
        }
    }

    /** GET /api/v1/places — sorted by name with optional q, category_id, price_level AND filters (FR-025, FR-026). */
    suspend fun getPlaces(
        query: String? = null,
        categoryId: Int? = null,
        priceLevel: String? = null
    ): ApiResult<List<Place>> {
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPrice = priceLevel?.trim()?.takeIf { it.isNotEmpty() }
        val result = safeApiCall(gson) {
            apiService.getPlaces(
                query = cleanQuery,
                categoryId = categoryId,
                priceLevel = cleanPrice
            )
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.places, result.message)
            is ApiResult.Error -> result
        }
    }

    /** GET /api/v1/places/{id} (FR-027). */
    suspend fun getPlace(id: Int): ApiResult<Place> {
        val result = safeApiCall(gson) { apiService.getPlace(id) }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.place, result.message)
            is ApiResult.Error -> result
        }
    }

    /** POST /api/v1/places — ADMIN only (FR-028). */
    suspend fun createPlace(request: PlaceRequest): ApiResult<Place> {
        val result = safeApiCall(gson) { apiService.createPlace(request) }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.place, result.message)
            is ApiResult.Error -> result
        }
    }

    /** PATCH /api/v1/places/{id} — ADMIN only (FR-029). */
    suspend fun updatePlace(id: Int, request: PlaceRequest): ApiResult<Place> {
        val result = safeApiCall(gson) { apiService.updatePlace(id, request) }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.place, result.message)
            is ApiResult.Error -> result
        }
    }

    /** DELETE /api/v1/places/{id} — ADMIN only, permanent delete (FR-030). */
    suspend fun deletePlace(id: Int): ApiResult<Unit> =
        safeEmptyApiCall(gson) { apiService.deletePlace(id) }
}
