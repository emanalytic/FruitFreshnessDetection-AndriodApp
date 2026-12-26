package com.eman.fruitfreshness.logic.admin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.local.AppSettingsStore
import com.eman.fruitfreshness.data.model.AdminFeedback
import com.eman.fruitfreshness.data.model.AdminOverview
import com.eman.fruitfreshness.data.model.AdminScan
import com.eman.fruitfreshness.data.model.AdminUser
import com.eman.fruitfreshness.data.model.FreshnessCategoryInfo
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.eman.fruitfreshness.data.repository.AdminRepository
import com.eman.fruitfreshness.data.repository.CatalogRepository
import com.eman.fruitfreshness.data.sync.PredictionSyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ChartPoint(val label: String, val count: Int)
data class AdminAnalytics(
    val activity: List<ChartPoint> = emptyList(),
    val topFruits: List<ChartPoint> = emptyList()
)

class AdminViewModel(
    private val repository: AdminRepository,
    private val catalogRepository: CatalogRepository,
    private val settingsStore: AppSettingsStore,
    private val appContext: Context
) : ViewModel() {

    val fruitTypes: StateFlow<List<FruitTypeInfo>> = catalogRepository.observeFruitTypes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<FreshnessCategoryInfo>> = catalogRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val users: StateFlow<List<AdminUser>> = repository.observeUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scans: StateFlow<List<AdminScan>> = combine(
        repository.observeScans(),
        users
    ) { rawScans, allUsers ->
        val byUid = allUsers.associateBy { it.uid }
        rawScans.map { scan ->
            val owner = byUid[scan.uid]
            scan.copy(
                userName = owner?.name?.ifBlank { owner.email } ?: "Deleted user",
                userEmail = owner?.email.orEmpty()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val feedback: StateFlow<List<AdminFeedback>> = repository.observeFeedback()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val overview: StateFlow<AdminOverview> = combine(users, scans, feedback) { u, s, f ->
        val today = startOfDay(System.currentTimeMillis())
        val dayAgo = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        val recentScanners = s.filter { it.createdAt >= dayAgo }.map { it.uid }.toSet()
        AdminOverview(
            totalUsers = u.size,
            totalScans = s.size,
            fresh = s.count { it.resultLabel == "Fresh" },
            rotten = s.count { it.resultLabel == "Rotten" },
            scansToday = s.count { it.createdAt >= today },
            activeUsers = u.count { (it.lastActiveAt != null && it.lastActiveAt >= dayAgo) || it.uid in recentScanners },
            totalFeedbackPending = f.count { it.status == "pending" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminOverview())

    // Scan filters
    val fruitFilter = MutableStateFlow("All")
    val resultFilter = MutableStateFlow("All")
    val userFilter = MutableStateFlow("All")
    val dateFilter = MutableStateFlow("All")
    val feedbackFilter = MutableStateFlow("All")
    val analyticsRange = MutableStateFlow("Daily")

    val fruitOptions: StateFlow<List<String>> = scans.map { list ->
        listOf("All") + list.map { it.fruit }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("All"))

    val userOptions: StateFlow<List<Pair<String, String>>> = users.map { list ->
        listOf("All" to "All users") + list.map { it.uid to it.name.ifBlank { it.email } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("All" to "All users"))

    val filteredScans: StateFlow<List<AdminScan>> = combine(
        scans, fruitFilter, resultFilter, userFilter, dateFilter
    ) { list, fruit, result, user, date ->
        val cutoff = when (date) {
            "Today" -> startOfDay(System.currentTimeMillis())
            "Last 7 days" -> System.currentTimeMillis() - 7 * DAY
            "Last 30 days" -> System.currentTimeMillis() - 30 * DAY
            else -> 0L
        }
        list.filter { scan ->
            (fruit == "All" || scan.fruit == fruit) &&
                (result == "All" || scan.resultLabel == result) &&
                (user == "All" || scan.uid == user) &&
                scan.createdAt >= cutoff
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFeedback: StateFlow<List<AdminFeedback>> = combine(feedback, feedbackFilter) { list, status ->
        if (status == "All") list else list.filter { it.status == status.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyActivity: StateFlow<List<ChartPoint>> = scans.map { buildActivity(it, "Daily") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val analytics: StateFlow<AdminAnalytics> = combine(scans, analyticsRange) { list, range ->
        val topFruits = list.groupingBy { it.fruit }.eachCount()
            .toList()
            .sortedByDescending { it.second }
            .take(6)
            .map { (name, count) -> ChartPoint(name, count) }
        AdminAnalytics(activity = buildActivity(list, range), topFruits = topFruits)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminAnalytics())

    val autoSync: StateFlow<Boolean> = settingsStore.autoSync
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setFruitFilter(value: String) { fruitFilter.value = value }
    fun setResultFilter(value: String) { resultFilter.value = value }
    fun setUserFilter(value: String) { userFilter.value = value }
    fun setDateFilter(value: String) { dateFilter.value = value }
    fun setFeedbackFilter(value: String) { feedbackFilter.value = value }
    fun setAnalyticsRange(value: String) { analyticsRange.value = value }
    fun clearMessage() { _message.value = null }

    fun setUserRole(uid: String, role: String) = runSafely("Role updated") {
        repository.setUserRole(uid, role)
    }

    fun setUserStatus(uid: String, status: String) = runSafely("Account status updated") {
        repository.setUserStatus(uid, status)
    }

    fun deleteUserProfile(uid: String) = runSafely("User profile removed") {
        repository.deleteUserProfile(uid)
    }

    fun setFeedbackStatus(id: String, status: String) = runSafely("Feedback updated") {
        repository.setFeedbackStatus(id, status)
    }

    fun submitFeedback(uid: String, userName: String, type: String, message: String, predictionId: String? = null) =
        runSafely("Thanks — your report was sent") {
            repository.submitFeedback(uid, userName, type, message, predictionId)
        }

    fun saveFruitTypes(items: List<FruitTypeInfo>) = runSafely("Fruit types saved") {
        catalogRepository.saveFruitTypes(items)
    }

    fun saveCategories(items: List<FreshnessCategoryInfo>) = runSafely("Freshness categories saved") {
        catalogRepository.saveCategories(items)
    }

    fun setAutoSync(enabled: Boolean) {
        settingsStore.setAutoSync(enabled)
        _message.value = if (enabled) "Auto-sync enabled" else "Auto-sync paused"
    }

    fun syncNow() {
        PredictionSyncScheduler.enqueue(appContext)
        _message.value = "Sync scheduled"
    }

    private fun runSafely(success: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                _message.value = success
            } catch (e: Exception) {
                _message.value = when {
                    e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
                        "Permission denied. Publish the latest firebase/firestore.rules."
                    else -> e.localizedMessage ?: "Action failed. Please try again."
                }
            }
        }
    }

    private fun buildActivity(list: List<AdminScan>, range: String): List<ChartPoint> {
        val now = System.currentTimeMillis()
        val dateLabel = SimpleDateFormat("EEE", Locale.getDefault())
        val monthLabel = SimpleDateFormat("MMM", Locale.getDefault())
        return when (range) {
            "Weekly" -> (7 downTo 0).map { week ->
                val end = now - week * 7 * DAY
                val start = end - 7 * DAY
                ChartPoint("W${8 - week}", list.count { it.createdAt in start until end })
            }
            "Monthly" -> (5 downTo 0).map { month ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.MONTH, -month)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                val end = cal.timeInMillis
                ChartPoint(monthLabel.format(Date(start)), list.count { it.createdAt in start until end })
            }
            else -> (6 downTo 0).map { day ->
                val start = startOfDay(now - day * DAY)
                val end = start + DAY
                ChartPoint(dateLabel.format(Date(start)), list.count { it.createdAt in start until end })
            }
        }
    }

    private fun startOfDay(time: Long): Long = Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    class Factory(
        private val repository: AdminRepository,
        private val catalogRepository: CatalogRepository,
        private val settingsStore: AppSettingsStore,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AdminViewModel::class.java)) {
                "Unknown ViewModel class: $modelClass"
            }
            return AdminViewModel(repository, catalogRepository, settingsStore, appContext) as T
        }
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
