package com.eman.fruitfreshness.data

import android.content.Context
import com.eman.fruitfreshness.data.local.AppDatabase
import com.eman.fruitfreshness.data.local.AppSettingsStore
import com.eman.fruitfreshness.data.local.ModelStore
import com.eman.fruitfreshness.data.model.ModelInfo
import com.eman.fruitfreshness.data.repository.AdminRepository
import com.eman.fruitfreshness.data.repository.AuthRepository
import com.eman.fruitfreshness.data.repository.CatalogRepository
import com.eman.fruitfreshness.data.repository.HistoryRepository
import com.eman.fruitfreshness.logic.predictor.FruitPredictor
import com.eman.fruitfreshness.logic.predictor.LiteRTFruitPredictor
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** Simple manual wiring (no Hilt): one container shared for the whole app. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val firestore = FirebaseFirestore.getInstance()
    private val database = AppDatabase.getInstance(appContext)

    val settingsStore = AppSettingsStore(appContext)

    val authRepository = AuthRepository(
        auth = FirebaseAuth.getInstance(),
        firestore = firestore,
        userDao = database.userDao()
    )

    val historyRepository = HistoryRepository(
        dao = database.predictionHistoryDao(),
        appContext = appContext,
        settingsStore = settingsStore,
        firestore = firestore
    )

    val adminRepository = AdminRepository(firestore)

    val catalogRepository = CatalogRepository(firestore)

    val modelInfo: ModelInfo = ModelInfo.from(appContext)

    val modelStore = ModelStore(appContext, firestore)

    // Real on-device model (fruit_freshness.tflite in assets, or an Admin-uploaded compatible model).
    val predictor: FruitPredictor = LiteRTFruitPredictor(modelStore).also {
        modelStore.onModelChanged = { it.reloadModel() }
    }
}
