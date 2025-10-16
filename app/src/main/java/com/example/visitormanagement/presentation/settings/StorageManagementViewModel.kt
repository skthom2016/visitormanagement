package com.example.visitormanagement.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitormanagement.data.repository.TieredVisitorRepository
import com.example.visitormanagement.domain.model.CleanupReport
import com.example.visitormanagement.domain.model.ManualSyncReport
import com.example.visitormanagement.domain.model.StorageStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StorageManagementViewModel @Inject constructor(
    private val repository: TieredVisitorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageManagementUiState())
    val uiState: StateFlow<StorageManagementUiState> = _uiState.asStateFlow()

    init {
        loadStorageStats()
    }

    fun loadStorageStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val stats = repository.getStorageStats()
                _uiState.value = _uiState.value.copy(
                    storageStats = stats,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load storage stats: ${e.message}"
                )
            }
        }
    }

    fun performManualCleanup() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCleaningUp = true, error = null, lastCleanupReport = null)
            try {
                val result = repository.performScheduledCleanup()
                if (result.isSuccess) {
                    val report = result.getOrNull()
                    _uiState.value = _uiState.value.copy(
                        isCleaningUp = false,
                        lastCleanupReport = report
                    )
                    // Reload stats after cleanup
                    loadStorageStats()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isCleaningUp = false,
                        error = "Cleanup failed: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isCleaningUp = false,
                    error = "Cleanup error: ${e.message}"
                )
            }
        }
    }

    fun performManualSync() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, error = null, lastSyncReport = null)
            try {
                val result = repository.performManualSync()
                if (result.isSuccess) {
                    val report = result.getOrNull()
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        lastSyncReport = report
                    )
                    // Reload stats after sync
                    loadStorageStats()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        error = "Sync failed: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    error = "Sync error: ${e.message}"
                )
            }
        }
    }

    fun dismissReport() {
        _uiState.value = _uiState.value.copy(lastCleanupReport = null, lastSyncReport = null)
    }
}

data class StorageManagementUiState(
    val storageStats: StorageStats? = null,
    val isLoading: Boolean = false,
    val isCleaningUp: Boolean = false,
    val isSyncing: Boolean = false,
    val lastCleanupReport: CleanupReport? = null,
    val lastSyncReport: ManualSyncReport? = null,
    val error: String? = null
)
