package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.local.HistoryFileStorage
import com.example.indofriendly.data.model.AiEntry
import com.example.indofriendly.data.remote.ApiResult
import com.example.indofriendly.data.repository.AiRepository
import com.example.indofriendly.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HistoryUiState(
    val entries: List<AiEntry> = emptyList(),
    val searchQuery: String = "",
    val selectedTopic: String? = null, // null = All, or "TRANSLATION" / "CULTURE"
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isExporting: Boolean = false,
    val exportMessage: String? = null,
    val exportError: String? = null
)

/**
 * Manages AI History listing, search/topic filtering (FR-018),
 * and UTF-8 local file export (FR-021, FR-022).
 */
class HistoryViewModel(
    private val aiRepository: AiRepository,
    private val authRepository: AuthRepository,
    private val historyFileStorage: HistoryFileStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var cachedStudentName: String? = null

    fun loadHistory() {
        searchJob?.cancel()
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = aiRepository.getHistory(state.searchQuery, state.selectedTopic)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            entries = result.data,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(searchQuery = query, exportMessage = null, exportError = null)
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadHistory()
        }
    }

    fun onTopicFilterChange(topic: String?) {
        _uiState.update {
            it.copy(selectedTopic = topic, exportMessage = null, exportError = null)
        }
        loadHistory()
    }

    fun clearExportNotice() {
        _uiState.update { it.copy(exportMessage = null, exportError = null) }
    }

    /**
     * Exports entries matching the active search + topic filter (FR-021, FR-022).
     * Shows "No entries to export" when empty and "Export failed" on I/O error.
     */
    fun exportCurrentEntries() {
        val current = _uiState.value
        if (current.isExporting) return
        if (current.entries.isEmpty()) {
            _uiState.update {
                it.copy(exportMessage = null, exportError = "No entries to export")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isExporting = true, exportMessage = null, exportError = null)
            }
            val studentName = resolveStudentName()
            val result = withContext(Dispatchers.IO) {
                historyFileStorage.exportEntries(studentName, current.entries)
            }
            result.fold(
                onSuccess = { fileName ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportMessage = "Exported to $fileName",
                            exportError = null
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportMessage = null,
                            exportError = "Export failed"
                        )
                    }
                }
            )
        }
    }

    private suspend fun resolveStudentName(): String {
        cachedStudentName?.let { return it }
        val profileResult = authRepository.getProfile()
        if (profileResult is ApiResult.Success) {
            cachedStudentName = profileResult.data.name
            return profileResult.data.name
        }
        return "International Student"
    }

    companion object {
        fun factory(
            aiRepository: AiRepository,
            authRepository: AuthRepository,
            historyFileStorage: HistoryFileStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HistoryViewModel(aiRepository, authRepository, historyFileStorage) as T
        }
    }
}
