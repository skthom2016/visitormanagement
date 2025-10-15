package com.example.visitormanagement.presentation.viewvisitors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitormanagement.domain.model.Visitor
import com.example.visitormanagement.domain.repository.VisitorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class ViewVisitorsUiState(
    val selectedDate: Long = System.currentTimeMillis(),
    val visitors: List<Visitor> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ViewVisitorsViewModel @Inject constructor(
    private val repository: VisitorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ViewVisitorsUiState())
    val uiState: StateFlow<ViewVisitorsUiState> = _uiState.asStateFlow()

    init {
        loadVisitorsForToday()
    }

    private fun loadVisitorsForToday() {
        val today = System.currentTimeMillis()
        onDateSelected(today)
    }

    fun onDateSelected(dateMillis: Long) {
        _uiState.update { it.copy(selectedDate = dateMillis, isLoading = true) }

        val calendar = Calendar.getInstance()
        calendar.timeInMillis = dateMillis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endOfDay = calendar.timeInMillis

        viewModelScope.launch {
            repository.getVisitorsByDate(startOfDay, endOfDay)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Failed to load visitors"
                        )
                    }
                }
                .collect { visitors ->
                    _uiState.update {
                        it.copy(
                            visitors = visitors,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }
}
