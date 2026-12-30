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

data class HistoryDetailUiState(
    val entry: AiEntry? = null,
    val personalNote: String = "",
    val noteError: String? = null,
    val isLoading: Boolean = true,
    val isSavingNote: Boolean = false,
    val isDeleting: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val saveMessage: String? = null,
    val errorMessage: String? = null,
    val deleted: Boolean = false
)

/**
 * Manages AI History Detail view, personal note editing (FR-019),
 * and confirmed permanent deletion (FR-020).
 */
class HistoryDetailViewModel(
    private val entryId: Int,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryDetailUiState())
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    init {
        loadEntry()
    }

    fun loadEntry() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = aiRepository.getEntry(entryId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            entry = result.data,
                            personalNote = result.data.personalNote.orEmpty(),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update {
            it.copy(personalNote = value, noteError = null, saveMessage = null, errorMessage = null)
        }
    }

    /** PATCH /api/v1/ai/history/{id} — only personal_note can change (FR-019). */
    fun saveNote() {
        val current = _uiState.value
        if (current.isSavingNote) return

        val validationError = Validators.personalNote(current.personalNote)
        if (validationError != null) {
            _uiState.update { it.copy(noteError = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingNote = true, noteError = null, saveMessage = null, errorMessage = null) }
            when (val result = aiRepository.updateNote(entryId, current.personalNote)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            entry = result.data,
                            personalNote = result.data.personalNote.orEmpty(),
                            isSavingNote = false,
                            saveMessage = "Personal note saved"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingNote = false,
                            noteError = result.fieldErrors["personal_note"],
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun requestDelete() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    /** DELETE /api/v1/ai/history/{id} after confirmation (FR-020). */
    fun confirmDelete() {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false, errorMessage = null) }
            when (val result = aiRepository.deleteEntry(entryId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isDeleting = false, deleted = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isDeleting = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    companion object {
        fun factory(entryId: Int, aiRepository: AiRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HistoryDetailViewModel(entryId, aiRepository) as T
            }
    }
}
