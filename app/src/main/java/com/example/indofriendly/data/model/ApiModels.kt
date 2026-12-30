package com.example.indofriendly.data.model

import com.google.gson.annotations.SerializedName

/**
 * Standard JSON envelope returned by every PHP API endpoint (SRS 4.4, 6.4).
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null,
    val errors: Map<String, String>? = null
)

// GET /api/v1/health
data class HealthData(
    val time: String
)

// GET /api/v1/categories (FR-024)
data class Category(
    val id: Int,
    val name: String,
    @SerializedName("group_type") val groupType: String,
    val description: String,
    @SerializedName("place_count") val placeCount: Int
)

data class CategoriesData(
    val categories: List<Category>
)

// GET /api/v1/places & GET /api/v1/places/{id} (FR-025 to FR-027)
data class Place(
    val id: Int,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String,
    val name: String,
    val address: String,
    val area: String,
    val description: String,
    @SerializedName("price_level") val priceLevel: String,
    @SerializedName("country_or_cuisine") val countryOrCuisine: String? = null,
    @SerializedName("taste_tag") val tasteTag: String? = null,
    @SerializedName("opening_hours") val openingHours: String? = null,
    @SerializedName("contact_info") val contactInfo: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class PlacesData(
    val places: List<Place>
)

data class PlaceData(
    val place: Place
)

// POST /api/v1/places & PATCH /api/v1/places/{id} (FR-028, FR-029)
data class PlaceRequest(
    val name: String,
    @SerializedName("category_id") val categoryId: Int,
    val address: String,
    val area: String,
    val description: String,
    @SerializedName("price_level") val priceLevel: String,
    @SerializedName("country_or_cuisine") val countryOrCuisine: String? = null,
    @SerializedName("taste_tag") val tasteTag: String? = null,
    @SerializedName("opening_hours") val openingHours: String? = null,
    @SerializedName("contact_info") val contactInfo: String? = null
)

// POST /api/v1/ai/ask & GET /api/v1/ai/history (FR-013 to FR-020)
data class AiEntry(
    val id: Int,
    val topic: String,
    val question: String,
    val answer: String,
    @SerializedName("answer_preview") val answerPreview: String,
    @SerializedName("personal_note") val personalNote: String? = null,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String
)

data class AiEntriesData(
    val entries: List<AiEntry>
)

data class AiEntryData(
    val entry: AiEntry
)

// POST /api/v1/ai/ask request body (FR-013)
data class AskAiRequest(
    val topic: String,
    val question: String
)

// PATCH /api/v1/ai/history/{id} request body (FR-019 - only personal_note can change)
data class UpdateNoteRequest(
    @SerializedName("personal_note") val personalNote: String
)
