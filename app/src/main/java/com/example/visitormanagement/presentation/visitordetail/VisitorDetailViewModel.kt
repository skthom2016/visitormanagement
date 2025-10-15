package com.example.visitormanagement.presentation.visitordetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitormanagement.domain.model.Visitor
import com.example.visitormanagement.domain.repository.VisitorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VisitorDetailViewModel @Inject constructor(
    private val repository: VisitorRepository
) : ViewModel() {

    private val _visitor = MutableStateFlow<Visitor?>(null)
    val visitor: StateFlow<Visitor?> = _visitor.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadVisitor(visitorId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            repository.getVisitorByIdFlow(visitorId)
                .catch { e ->
                    _error.value = e.message ?: "Failed to load visitor details"
                    _isLoading.value = false
                }
                .collect { visitorData ->
                    _visitor.value = visitorData
                    _isLoading.value = false
                }
        }
    }
}
