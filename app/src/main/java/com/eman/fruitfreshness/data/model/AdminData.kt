package com.eman.fruitfreshness.data.model

/** User row shown in the admin user management section. */
data class AdminUser(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    val status: String,
    val createdAt: Long? = null,
    val lastActiveAt: Long? = null
) {
    val isAdmin: Boolean get() = role == "admin"
    val isActive: Boolean get() = status == "active"
}

/** Scan row shown in the admin scan activity and analytics sections. */
data class AdminScan(
    val id: String,
    val uid: String,
    val fruit: String,
    val category: String?,
    val confidence: Float,
    val createdAt: Long,
    val recommendation: String = "",
    val isUncertain: Boolean = false,
    val userName: String = "",
    val userEmail: String = ""
) {
    val resultLabel: String
        get() = when {
            isUncertain || category == null -> "Uncertain"
            category.equals("Rotten", ignoreCase = true) -> "Rotten"
            else -> "Fresh"
        }
}

/** Feedback / reported issue submitted by a user. */
data class AdminFeedback(
    val id: String,
    val uid: String,
    val userName: String,
    val type: String,
    val message: String,
    val status: String, // "pending" or "resolved"
    val predictionId: String? = null,
    val createdAt: Long = 0L
)

data class AdminOverview(
    val totalUsers: Int = 0,
    val totalScans: Int = 0,
    val fresh: Int = 0,
    val rotten: Int = 0,
    val scansToday: Int = 0,
    val activeUsers: Int = 0,
    val totalFeedbackPending: Int = 0
)
