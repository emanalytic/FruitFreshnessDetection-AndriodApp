package com.eman.fruitfreshness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One saved analysis. Stored locally first (offline support).
 * [MODEL PLACEHOLDER] isDemo marks fake results so they can be removed/ignored later.
 */
@Entity(tableName = "prediction_history")
data class PredictionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val imagePath: String,
    val fruit: String,
    val category: String?,      // "Fresh", "Rotten", or null when uncertain
    val confidence: Float,
    val recommendation: String,
    val isDemo: Boolean,
    val isUncertain: Boolean,
    val reason: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false // [SYNC PLACEHOLDER] Step 5b/WorkManager will upload unsynced rows.
)
