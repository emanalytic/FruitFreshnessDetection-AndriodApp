package com.eman.fruitfreshness.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.eman.fruitfreshness.data.local.AppDatabase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Uploads locally saved, unsynced prediction rows to Firestore (collection "predictions").
 * Runs only when the network constraint is met. Safe to retry: document id is the local row id,
 * and writes are idempotent. Never uploads rows belonging to a different signed-in user.
 */
class PredictionSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val dao = AppDatabase.getInstance(applicationContext).predictionHistoryDao()
            val unsynced = dao.getUnsynced()
            if (unsynced.isEmpty()) return Result.success()

            val auth = FirebaseAuth.getInstance()
            val firestore = FirebaseFirestore.getInstance()
            val currentUid = auth.currentUser?.uid ?: return Result.success()

            for (row in unsynced) {
                // Only the owner can upload their row (matches Firestore rules: request.resource.data.uid == auth.uid).
                if (row.userId != currentUid) continue
                val data = hashMapOf(
                    "uid" to row.userId,
                    "localId" to row.id,
                    "imagePath" to row.imagePath,
                    "fruit" to row.fruit,
                    "category" to row.category,
                    "confidence" to row.confidence,
                    "recommendation" to row.recommendation,
                    "isDemo" to row.isDemo,
                    "isUncertain" to row.isUncertain,
                    "reason" to row.reason,
                    "createdAtMs" to row.createdAt
                )
                firestore.collection("predictions")
                    .document("${row.userId}_${row.id}") // stable id = idempotent retry
                    .set(data)
                    .await()
                dao.markSynced(row.id)
            }
            // Keep the user's "recently active" timestamp current for the admin dashboard.
            try {
                firestore.collection("users").document(currentUid)
                    .update("lastActiveAt", FieldValue.serverTimestamp())
                    .await()
            } catch (_: Exception) {
                // Non-critical metadata; do not fail the sync.
            }
            Result.success()
        } catch (_: Exception) {
            // Offline / Firebase not ready / permission issue: retry later without crashing.
            Result.retry()
        }
    }
}
