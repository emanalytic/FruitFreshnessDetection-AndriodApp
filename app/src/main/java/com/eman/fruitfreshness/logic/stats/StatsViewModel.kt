package com.eman.fruitfreshness.logic.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.logic.admin.ChartPoint
import com.eman.fruitfreshness.data.repository.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StatsUiState(
    val total: Int = 0,
    val fresh: Int = 0,
    val rotten: Int = 0,
    val demo: Int = 0,
    val daily: List<ChartPoint> = emptyList(),
    val fruits: List<ChartPoint> = emptyList()
)

class StatsViewModel(historyRepository: HistoryRepository, userId: String) : ViewModel() {
    val uiState: StateFlow<StatsUiState> = historyRepository.observeHistory(userId)
        .map { rows ->
            val now = System.currentTimeMillis()
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val daily = (6 downTo 0).map { offset ->
                val start = Calendar.getInstance().apply {
                    timeInMillis = now - offset * DAY
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                ChartPoint(dayFormat.format(Date(start)), rows.count { it.createdAt in start until start + DAY })
            }
            val fruits = rows.groupingBy { it.fruit }.eachCount()
                .toList().sortedByDescending { it.second }.take(5)
                .map { (name, count) -> ChartPoint(name, count) }
            StatsUiState(
                total = rows.size,
                fresh = rows.count { it.category.equals("Fresh", ignoreCase = true) },
                rotten = rows.count { it.category.equals("Rotten", ignoreCase = true) },
                demo = rows.count { it.isDemo },
                daily = daily,
                fruits = fruits
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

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

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
