package com.eman.fruitfreshness.logic.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.local.PredictionHistoryEntity
import com.eman.fruitfreshness.data.model.displayFruitLabel
import com.eman.fruitfreshness.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    private val userId: String
) : ViewModel() {
    val history: StateFlow<List<PredictionHistoryEntity>> =
        historyRepository.observeHistory(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // UC-08: search and filter saved scans.
    val searchQuery = MutableStateFlow("")
    val resultFilter = MutableStateFlow("All") // All | Fresh | Rotten | Uncertain
    val fruitFilter = MutableStateFlow("All")
    val dateFilter = MutableStateFlow("All") // All | Today | Last 7 days | Last 30 days

    val fruitOptions: StateFlow<List<String>> = history.map { list ->
        listOf("All") + list.map { it.fruit.displayFruitLabel() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("All"))

    val filteredHistory: StateFlow<List<PredictionHistoryEntity>> = combine(
        history, searchQuery, resultFilter, fruitFilter, dateFilter
    ) { list, query, result, fruit, date ->
        val trimmed = query.trim()
        val cutoff = when (date) {
            "Today" -> startOfDay(System.currentTimeMillis())
            "Last 7 days" -> System.currentTimeMillis() - 7 * DAY
            "Last 30 days" -> System.currentTimeMillis() - 30 * DAY
            else -> 0L
        }
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        list.filter { item ->
            val label = resultLabel(item)
            val fruitName = item.fruit.displayFruitLabel()
            val matchesResult = result == "All" || label == result
            val matchesFruit = fruit == "All" || fruitName == fruit
            val matchesDate = item.createdAt >= cutoff
            val matchesQuery = trimmed.isBlank() || listOf(
                fruitName,
                label,
                item.recommendation,
                item.reason.orEmpty(),
                dateFormat.format(Date(item.createdAt)),
                "${(item.confidence * 100).toInt()}%"
            ).any { it.contains(trimmed, ignoreCase = true) }
            matchesResult && matchesFruit && matchesDate && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSearchQuery(value: String) { searchQuery.value = value }
    fun setResultFilter(value: String) { resultFilter.value = value }
    fun setFruitFilter(value: String) { fruitFilter.value = value }
    fun setDateFilter(value: String) { dateFilter.value = value }

    fun clearFilters() {
        searchQuery.value = ""
        resultFilter.value = "All"
        fruitFilter.value = "All"
        dateFilter.value = "All"
    }

    fun delete(item: PredictionHistoryEntity) {
        viewModelScope.launch {
            try {
                historyRepository.delete(userId, item)
            } catch (_: Exception) {
                // Ignore deletion errors; Room state stays consistent.
            }
        }
    }

    private fun resultLabel(item: PredictionHistoryEntity): String = when {
        item.isUncertain || item.category == null -> "Uncertain"
        item.category.equals("Rotten", ignoreCase = true) -> "Rotten"
        else -> "Fresh"
    }

    private fun startOfDay(time: Long): Long = Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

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

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
