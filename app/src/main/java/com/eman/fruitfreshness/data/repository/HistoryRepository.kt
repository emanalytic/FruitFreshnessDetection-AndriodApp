package com.eman.fruitfreshness.data.repository

import android.content.Context
import com.eman.fruitfreshness.data.local.PredictionHistoryDao
import com.eman.fruitfreshness.data.local.PredictionHistoryEntity
import com.eman.fruitfreshness.data.sync.PredictionSyncScheduler
import com.eman.fruitfreshness.logic.predictor.FruitPrediction
import kotlinx.coroutines.flow.Flow

/** Local-first history storage. Saves to Room first, then schedules Firestore sync. */
class HistoryRepository(
    private val dao: PredictionHistoryDao,
    private val appContext: Context
) {

    fun observeHistory(userId: String): Flow<List<PredictionHistoryEntity>> = dao.observeForUser(userId)

    fun observeTotalCount(userId: String): Flow<Int> = dao.observeCount(userId)

    fun observeFreshCount(userId: String): Flow<Int> = dao.observeCategoryCount(userId, "Fresh")

    fun observeRottenCount(userId: String): Flow<Int> = dao.observeCategoryCount(userId, "Rotten")

    fun observeDemoCount(userId: String): Flow<Int> = dao.observeDemoCount(userId)

    suspend fun save(userId: String, imagePath: String, prediction: FruitPrediction) {
        dao.insert(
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
        // Schedule background upload. If offline, WorkManager waits for network.
        PredictionSyncScheduler.enqueue(appContext)
    }
}
