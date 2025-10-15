package com.example.visitormanagement.presentation.visitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitormanagement.domain.model.*
import com.example.visitormanagement.domain.repository.VisitorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewVisitorViewModel @Inject constructor(
    private val repository: VisitorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewVisitorUiState())
    val uiState: StateFlow<NewVisitorUiState> = _uiState.asStateFlow()

    private val _destinations = MutableStateFlow<List<Destination>>(emptyList())
    val destinations: StateFlow<List<Destination>> = _destinations.asStateFlow()

    fun onDestinationTypeSelected(type: DestinationType) {
        _uiState.update { it.copy(selectedDestinationType = type) }
        loadDestinations(type)
    }

    fun onDestinationSelected(destination: Destination) {
        _uiState.update { it.copy(selectedDestination = destination) }
    }

    fun onVisitorNameChanged(name: String) {
        _uiState.update { it.copy(visitorName = name) }
    }

    fun onPhoneNumberChanged(phone: String) {
        _uiState.update { it.copy(phoneNumber = phone) }
    }

    fun onIdTypeSelected(idType: IdType) {
        _uiState.update { it.copy(idType = idType) }
    }

    fun onIdNumberChanged(idNumber: String) {
        _uiState.update { it.copy(idNumber = idNumber) }
    }

    fun onPurposeChanged(purpose: String) {
        _uiState.update { it.copy(purpose = purpose) }
    }

    fun onExpectedDurationChanged(duration: String) {
        _uiState.update { it.copy(expectedDuration = duration) }
    }

    fun onEscortRequiredChanged(required: Boolean) {
        _uiState.update { it.copy(escortRequired = required) }
    }

    fun onPhotoTaken(photoPath: String) {
        _uiState.update { it.copy(photoPath = photoPath) }
    }

    private fun loadDestinations(type: DestinationType) {
        viewModelScope.launch {
            repository.getDestinations(type).collect { destinations ->
                _destinations.value = destinations
            }
            // Refresh from backend
            repository.refreshDestinations(type)
        }
    }

    fun saveVisitor() {
        val state = _uiState.value

        if (state.visitorName.isBlank() || state.selectedDestination == null) {
            _uiState.update { it.copy(error = "Please fill required fields") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val visitor = Visitor(
                visitorName = state.visitorName,
                phoneNumber = state.phoneNumber.takeIf { it.isNotBlank() },
                idType = state.idType,
                idNumber = state.idNumber.takeIf { it.isNotBlank() },
                purpose = state.purpose.takeIf { it.isNotBlank() },
                destination = state.selectedDestination!!,
                checkInTime = System.currentTimeMillis(),
                photoPath = state.photoPath,
                expectedDuration = state.expectedDuration.takeIf { it.isNotBlank() },
                escortRequired = state.escortRequired
            )

            repository.saveVisitor(visitor)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, success = true) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Failed to save visitor")
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

data class NewVisitorUiState(
    val selectedDestinationType: DestinationType? = null,
    val selectedDestination: Destination? = null,
    val visitorName: String = "",
    val phoneNumber: String = "",
    val idType: IdType? = null,
    val idNumber: String = "",
    val purpose: String = "",
    val expectedDuration: String = "",
    val escortRequired: Boolean = false,
    val photoPath: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)
