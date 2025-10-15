package com.example.visitormanagement.presentation.visitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitormanagement.domain.model.Visitor
import com.example.visitormanagement.domain.repository.VisitorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VisitorLogViewModel @Inject constructor(
    private val repository: VisitorRepository
) : ViewModel() {

    val visitors: StateFlow<List<Visitor>> = repository.getAllVisitors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    fun syncNow() {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing
            repository.syncVisitors()
                .onSuccess { count ->
                    _syncStatus.value = SyncStatus.Success(count)
                }
                .onFailure { error ->
                    _syncStatus.value = SyncStatus.Error(error.message ?: "Sync failed")
                }
        }
    }

    fun checkoutVisitor(visitorId: Long, exitPhotoPath: String? = null) {
        viewModelScope.launch {
            repository.checkoutVisitor(
                id = visitorId,
                checkOutTime = System.currentTimeMillis(),
                exitPhotoPath = exitPhotoPath
            )
        }
    }
}

sealed class SyncStatus {
    object Idle : SyncStatus()
    object Syncing : SyncStatus()
    data class Success(val count: Int) : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}
