package com.eman.fruitfreshness.logic.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.repository.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val total: Int = 0,
    val fresh: Int = 0,
    val rotten: Int = 0,
    val demo: Int = 0
)

class StatsViewModel(historyRepository: HistoryRepository, userId: String) : ViewModel() {
    val uiState: StateFlow<StatsUiState> = combine(
        historyRepository.observeTotalCount(userId),
        historyRepository.observeFreshCount(userId),
        historyRepository.observeRottenCount(userId),
        historyRepository.observeDemoCount(userId)
    ) { total, fresh, rotten, demo ->
        StatsUiState(total = total, fresh = fresh, rotten = rotten, demo = demo)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    class Factory(
        private val historyRepository: HistoryRepository,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(StatsViewModel::class.java)) {
                "Unknown ViewModel class: $modelClass"
            }
            return StatsViewModel(historyRepository, userId) as T
        }
    }
}
