package com.eman.fruitfreshness.logic.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.local.PredictionHistoryEntity
import com.eman.fruitfreshness.data.repository.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    private val userId: String
) : ViewModel() {
    val history: StateFlow<List<PredictionHistoryEntity>> =
        historyRepository.observeHistory(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(item: PredictionHistoryEntity) {
        viewModelScope.launch {
            try {
                historyRepository.delete(userId, item)
            } catch (_: Exception) {
                // Ignore deletion errors; Room state stays consistent.
            }
        }
    }

    class Factory(
        private val historyRepository: HistoryRepository,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
                "Unknown ViewModel class: $modelClass"
            }
            return HistoryViewModel(historyRepository, userId) as T
        }
    }
}
