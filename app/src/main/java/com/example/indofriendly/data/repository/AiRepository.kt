package com.example.indofriendly.data.repository

import com.example.indofriendly.data.model.AiEntry
import com.example.indofriendly.data.model.AskAiRequest
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.remote.ApiService
import com.example.indofriendly.data.remote.safeApiCall
import com.google.gson.Gson

/**
 * Coordinates AI Assistant calls through the PHP backend only (FR-013 to FR-016, NFR-010).
 * The Android app never contacts the Gemini API directly.
 */
class AiRepository(
    private val apiService: ApiService,
    private val gson: Gson
) {
    /** Sends a student question + topic to POST /api/v1/ai/ask and returns the saved entry. */
    suspend fun ask(topic: String, question: String): ApiResult<AiEntry> {
        val result = safeApiCall(gson) {
            apiService.askAi(
                AskAiRequest(
                    topic = topic,
                    question = question.trim()
                )
            )
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.entry, result.message)
            is ApiResult.Error -> result
        }
    }
}
