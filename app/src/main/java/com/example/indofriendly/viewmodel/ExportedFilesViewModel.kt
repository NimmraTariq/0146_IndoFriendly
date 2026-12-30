package com.example.indofriendly.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.indofriendly.data.local.ExportedFileItem
import com.example.indofriendly.data.local.HistoryFileStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExportedFilesUiState(
    val files: List<ExportedFileItem> = emptyList(),
    val isLoading: Boolean = true,
    val selectedFileName: String? = null,
    val selectedFileContent: String? = null,
    val errorMessage: String? = null
)

/**
 * Lists exported AI history files newest first and reads selected files in-app (UC-08, FR-023).
 */
class ExportedFilesViewModel(
    private val historyFileStorage: HistoryFileStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExportedFilesUiState())
    val uiState: StateFlow<ExportedFilesUiState> = _uiState.asStateFlow()

    init {
        loadFiles()
    }

    fun loadFiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val list = withContext(Dispatchers.IO) {
                historyFileStorage.listExportedFiles()
            }
            _uiState.update { it.copy(files = list, isLoading = false) }
        }
    }

    /** Opens a file inside the app; shows "Cannot open file" if missing/unreadable (FR-023). */
    fun openFile(fileName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                historyFileStorage.readExportedFile(fileName)
            }
            result.fold(
                onSuccess = { text ->
                    _uiState.update {
                        it.copy(
                            selectedFileName = fileName,
                            selectedFileContent = text,
                            errorMessage = null
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            selectedFileName = null,
                            selectedFileContent = null,
                            errorMessage = "Cannot open file"
                        )
                    }
                }
            )
        }
    }

    fun closeViewer() {
        _uiState.update {
            it.copy(selectedFileName = null, selectedFileContent = null, errorMessage = null)
        }
    }

    companion object {
        fun factory(historyFileStorage: HistoryFileStorage): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ExportedFilesViewModel(historyFileStorage) as T
            }
    }
}
