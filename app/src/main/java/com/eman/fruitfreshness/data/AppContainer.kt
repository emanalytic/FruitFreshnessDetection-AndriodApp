package com.eman.fruitfreshness.data

import android.content.Context
import com.eman.fruitfreshness.data.local.AppDatabase
import com.eman.fruitfreshness.data.repository.AuthRepository
import com.eman.fruitfreshness.data.repository.HistoryRepository
import com.eman.fruitfreshness.logic.predictor.FruitPredictor
import com.eman.fruitfreshness.logic.predictor.LiteRTFruitPredictor
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** Simple manual wiring (no Hilt): one container shared for the whole app. */
class AppContainer(context: Context) {
    private val database = AppDatabase.getInstance(context)

    val authRepository = AuthRepository(
        auth = FirebaseAuth.getInstance(),
        firestore = FirebaseFirestore.getInstance(),
        userDao = database.userDao()
    )

    val historyRepository = HistoryRepository(
        dao = database.predictionHistoryDao(),
        appContext = context.applicationContext
    )

    // Real on-device model (fruit_freshness.tflite in assets). Swapped in per model spec.
    val predictor: FruitPredictor = LiteRTFruitPredictor(context)
}
