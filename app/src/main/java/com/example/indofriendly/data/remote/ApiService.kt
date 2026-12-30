package com.example.indofriendly.data.remote

import com.example.indofriendly.data.model.AiEntriesData
import com.example.indofriendly.data.model.AiEntryData
import com.example.indofriendly.data.model.ApiResponse
import com.example.indofriendly.data.model.AskAiRequest
import com.example.indofriendly.data.model.AuthResponse
import com.example.indofriendly.data.model.CategoriesData
import com.example.indofriendly.data.model.HealthData
import com.example.indofriendly.data.model.LoginRequest
import com.example.indofriendly.data.model.LogoutRequest
import com.example.indofriendly.data.model.PlaceData
import com.example.indofriendly.data.model.PlaceRequest
import com.example.indofriendly.data.model.PlacesData
import com.example.indofriendly.data.model.RefreshRequest
import com.example.indofriendly.data.model.RegisterRequest
import com.example.indofriendly.data.model.UpdateNoteRequest
import com.example.indofriendly.data.model.UserData
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Separate synchronous interface used ONLY by TokenAuthenticator (FR-004)
 * on a plain OkHttpClient without an Authenticator to avoid infinite 401 loops.
 */
interface AuthRefreshApi {
    @POST("auth/refresh")
    fun refresh(@Body request: RefreshRequest): Call<ApiResponse<AuthResponse>>
}

/**
 * Complete Retrofit contract for all 17 endpoints in SRS Section 6.4.
 * Note: Paths have NO leading '/' so Retrofit appends them after BASE_URL (/api/v1/).
 */
interface ApiService {

    // Health (Public)
    @GET("health")
    suspend fun health(): Response<ApiResponse<HealthData>>

    // Auth (FR-001, FR-002, FR-003, FR-006)
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<UserData>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthResponse>>

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<ApiResponse<AuthResponse>>

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<ApiResponse<Any?>>

    // Profile (FR-012)
    @GET("me")
    suspend fun me(): Response<ApiResponse<UserData>>

    // Categories (FR-024 - read-only)
    @GET("categories")
    suspend fun getCategories(): Response<ApiResponse<CategoriesData>>

    // Places (FR-025 to FR-030)
    @GET("places")
    suspend fun getPlaces(
        @Query("q") query: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("price_level") priceLevel: String? = null
    ): Response<ApiResponse<PlacesData>>

    @GET("places/{id}")
    suspend fun getPlace(@Path("id") id: Int): Response<ApiResponse<PlaceData>>

    @POST("places")
    suspend fun createPlace(@Body request: PlaceRequest): Response<ApiResponse<PlaceData>>

    @PATCH("places/{id}")
    suspend fun updatePlace(
        @Path("id") id: Int,
        @Body request: PlaceRequest
    ): Response<ApiResponse<PlaceData>>

    @DELETE("places/{id}")
    suspend fun deletePlace(@Path("id") id: Int): Response<ApiResponse<Any?>>

    // AI Assistant & History (FR-013 to FR-020 - STUDENT only)
    @POST("ai/ask")
    suspend fun askAi(@Body request: AskAiRequest): Response<ApiResponse<AiEntryData>>

    @GET("ai/history")
    suspend fun getAiHistory(
        @Query("q") query: String? = null,
        @Query("topic") topic: String? = null
    ): Response<ApiResponse<AiEntriesData>>

    @GET("ai/history/{id}")
    suspend fun getAiEntry(@Path("id") id: Int): Response<ApiResponse<AiEntryData>>

    @PATCH("ai/history/{id}")
    suspend fun updateAiNote(
        @Path("id") id: Int,
        @Body request: UpdateNoteRequest
    ): Response<ApiResponse<AiEntryData>>

    @DELETE("ai/history/{id}")
    suspend fun deleteAiEntry(@Path("id") id: Int): Response<ApiResponse<Any?>>
}
