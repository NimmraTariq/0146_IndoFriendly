package com.example.indofriendly.data.remote

import com.example.indofriendly.data.model.ApiResponse
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Common result type returned by repositories to ViewModels.
 * Keeps Retrofit/HTTP details out of UI and ViewModel code (NFR-013).
 */
sealed class ApiResult<out T> {
    data class Success<T>(
        val data: T,
        val message: String = ""
    ) : ApiResult<T>()

    data class Error(
        val message: String,
        val fieldErrors: Map<String, String> = emptyMap(),
        val code: Int? = null
    ) : ApiResult<Nothing>()
}

// Lightweight DTO used only when parsing non-2xx JSON error bodies
private data class ErrorEnvelope(
    val message: String? = null,
    val errors: Map<String, String>? = null
)

/** Executes an API call that returns non-null data inside the ApiResponse envelope. */
suspend fun <T> safeApiCall(
    gson: Gson,
    call: suspend () -> Response<ApiResponse<T>>
): ApiResult<T> {
    return try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            ApiResult.Success(data = body.data, message = body.message)
        } else {
            parseError(gson, response)
        }
    } catch (_: SocketTimeoutException) {
        ApiResult.Error("The request timed out. Please try again.")
    } catch (_: IOException) {
        ApiResult.Error("Cannot reach the server. Check your connection.")
    } catch (_: Exception) {
        ApiResult.Error("Unexpected error occurred. Please try again.")
    }
}

/** Executes an API call whose successful data payload is null (logout, delete). */
suspend fun safeEmptyApiCall(
    gson: Gson,
    call: suspend () -> Response<ApiResponse<Any?>>
): ApiResult<Unit> {
    return try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            ApiResult.Success(data = Unit, message = body.message)
        } else {
            parseError(gson, response)
        }
    } catch (_: SocketTimeoutException) {
        ApiResult.Error("The request timed out. Please try again.")
    } catch (_: IOException) {
        ApiResult.Error("Cannot reach the server. Check your connection.")
    } catch (_: Exception) {
        ApiResult.Error("Unexpected error occurred. Please try again.")
    }
}

private fun <T> parseError(gson: Gson, response: Response<ApiResponse<T>>): ApiResult.Error {
    val rawError = response.errorBody()?.string()
    val parsed = try {
        if (!rawError.isNullOrBlank()) gson.fromJson(rawError, ErrorEnvelope::class.java) else null
    } catch (_: Exception) {
        null
    }
    val message = parsed?.message
        ?: response.body()?.message
        ?: when (response.code()) {
            401 -> "Please log in again"
            403 -> "You are not allowed to do this"
            404 -> "Item not found"
            502 -> "The AI service returned an error. Please try again."
            504 -> "The AI service took too long to answer. Please try again."
            else -> "Request failed (${response.code()})"
        }
    return ApiResult.Error(
        message = message,
        fieldErrors = parsed?.errors ?: response.body()?.errors ?: emptyMap(),
        code = response.code()
    )
}