package com.eman.fruitfreshness.data.repository

import android.content.Context
import com.eman.fruitfreshness.data.local.AppSettingsStore
import com.eman.fruitfreshness.data.local.PredictionHistoryDao
import com.eman.fruitfreshness.data.local.PredictionHistoryEntity
import com.eman.fruitfreshness.data.sync.PredictionSyncScheduler
import com.eman.fruitfreshness.logic.predictor.FruitPrediction
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.io.File

/** Local-first history storage. Saves to Room first, then schedules Firestore sync. */
class HistoryRepository(
    private val dao: PredictionHistoryDao,
    private val appContext: Context,
    private val settingsStore: AppSettingsStore,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observeHistory(userId: String): Flow<List<PredictionHistoryEntity>> = dao.observeForUser(userId)

    fun observeTotalCount(userId: String): Flow<Int> = dao.observeCount(userId)

    fun observeFreshCount(userId: String): Flow<Int> = dao.observeCategoryCount(userId, "Fresh")

    fun observeRottenCount(userId: String): Flow<Int> = dao.observeCategoryCount(userId, "Rotten")

    fun observeDemoCount(userId: String): Flow<Int> = dao.observeDemoCount(userId)

    suspend fun save(userId: String, imagePath: String, prediction: FruitPrediction): Long {
        val id = dao.insert(
            PredictionHistoryEntity(
                userId = userId,
                imagePath = imagePath,
                fruit = prediction.fruit,
                category = prediction.category?.displayName,
                confidence = prediction.confidence,
                recommendation = prediction.recommendation,
                isDemo = prediction.isDemo,
                isUncertain = prediction.isUncertain,
                reason = prediction.reason,
                synced = false
            )
        )
        // Schedule background upload when auto-sync is enabled (offline: WorkManager waits for network).
        if (settingsStore.autoSync.value) {
            PredictionSyncScheduler.enqueue(appContext)
        }
        return id
    }

    /** Lets the user optionally label which item they scanned (the model itself does not identify fruit). */
    suspend fun updateFruit(userId: String, id: Long, fruit: String) {
        val row = dao.getById(id) ?: return
        if (row.userId != userId) return
        dao.updateFruit(id, fruit)
        // Best-effort cloud update; offline changes stay local until the next upload.
        try {
            firestore.collection("predictions")
                .document("${userId}_${id}")
                .update("fruit", fruit)
                .await()
        } catch (_: Exception) {
            // Ignore network/permission errors; local history remains correct.
        }
    }

    /** Deletes a scan from this device and best-effort from Firestore (owner or admin only). */
    suspend fun delete(userId: String, item: PredictionHistoryEntity) {
        if (item.userId != userId) return
        try {
            firestore.collection("predictions")
                .document("${userId}_${item.id}")
                .delete()
                .await()
        } catch (_: Exception) {
            // Offline or the row was never synced; still remove it locally.
        }
        dao.delete(item)
        try {
            File(item.imagePath).delete()
        } catch (_: Exception) {
            // Ignore missing/inaccessible image files.
        }
    }
}
