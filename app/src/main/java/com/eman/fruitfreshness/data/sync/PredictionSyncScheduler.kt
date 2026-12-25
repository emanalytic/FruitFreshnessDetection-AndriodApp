package com.eman.fruitfreshness.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/** Enqueues a background sync of unsynced prediction rows to Firestore. */
object PredictionSyncScheduler {
    private const val UNIQUE_WORK_NAME = "prediction-sync"

    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<PredictionSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP, // don't duplicate if one is already waiting/running
            request
        )
    }
}
