package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.model.AiEntry
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.AiRepository
import com.example.indofriendly.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val topic: String = TOPIC_TRANSLATION, // FR-013: TRANSLATION is the default topic
    val question: String = "",
    val questionError: String? = null,
    val isLoading: Boolean = false,
    val latestEntry: AiEntry? = null,
    val errorMessage: String? = null
) {
    companion object {
        const val TOPIC_TRANSLATION = "TRANSLATION"
        const val TOPIC_CULTURE = "CULTURE"
    }
}

/**
 * Manages AI Language & Culture Assistant state and requests (UC-04, FR-013 to FR-017, NFR-013).
 */
class AssistantViewModel(private val aiRepository: AiRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onTopicChange(topic: String) {
        if (topic == AssistantUiState.TOPIC_TRANSLATION || topic == AssistantUiState.TOPIC_CULTURE) {
            _uiState.update { it.copy(topic = topic, errorMessage = null) }
        }
    }

    fun onQuestionChange(value: String) {
        _uiState.update { it.copy(question = value, questionError = null, errorMessage = null) }
    }

    /**
     * Validates and submits POST /api/v1/ai/ask (FR-013).
     * Also invoked by the Retry button on failure; typed question is kept on failure (FR-017).
     */
    fun submitQuestion() {
        val current = _uiState.value
        if (current.isLoading) return

        val validationError = Validators.aiQuestion(current.question)
        if (validationError != null) {
            _uiState.update { it.copy(questionError = validationError, errorMessage = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    questionError = null,
                    errorMessage = null
                )
            }
            when (val result = aiRepository.ask(current.topic, current.question)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestEntry = result.data,
                            question = "",
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    // FR-017: keep typed question on failure so the student can retry
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            questionError = result.fieldErrors["question"],
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(aiRepository: AiRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AssistantViewModel(aiRepository) as T
            }
    }
}
