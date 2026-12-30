package com.example.indofriendly.data.repository

import com.example.indofriendly.data.model.AiEntry
import com.example.indofriendly.data.model.AskAiRequest
import com.example.indofriendly.data.model.UpdateNoteRequest
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.remote.ApiService
import com.example.indofriendly.data.remote.safeApiCall
import com.example.indofriendly.data.remote.safeEmptyApiCall
import com.google.gson.Gson

/**
 * Coordinates AI Assistant and AI History CRUDS through the PHP backend only
 * (FR-010, FR-013 to FR-020, NFR-010). The Android app never contacts Gemini directly.
 */
class AiRepository(
    private val apiService: ApiService,
    private val gson: Gson
) {
    /** POST /api/v1/ai/ask (FR-013 to FR-016) */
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

    /** GET /api/v1/ai/history with optional keyword q and topic filter (FR-018) */
    suspend fun getHistory(query: String? = null, topic: String? = null): ApiResult<List<AiEntry>> {
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        val cleanTopic = topic?.trim()?.takeIf { it.isNotEmpty() }
        val result = safeApiCall(gson) {
            apiService.getAiHistory(query = cleanQuery, topic = cleanTopic)
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.entries, result.message)
            is ApiResult.Error -> result
        }
    }

    /** GET /api/v1/ai/history/{id} (FR-010, FR-018) */
    suspend fun getEntry(id: Int): ApiResult<AiEntry> {
        val result = safeApiCall(gson) { apiService.getAiEntry(id) }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.entry, result.message)
            is ApiResult.Error -> result
        }
    }

    /** PATCH /api/v1/ai/history/{id} — only personal_note can change (FR-019) */
    suspend fun updateNote(id: Int, personalNote: String): ApiResult<AiEntry> {
        val result = safeApiCall(gson) {
            apiService.updateAiNote(id, UpdateNoteRequest(personalNote.trim()))
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.entry, result.message)
            is ApiResult.Error -> result
        }
    }

    /** DELETE /api/v1/ai/history/{id} — permanent delete (FR-020) */
    suspend fun deleteEntry(id: Int): ApiResult<Unit> =
        safeEmptyApiCall(gson) { apiService.deleteAiEntry(id) }
}
