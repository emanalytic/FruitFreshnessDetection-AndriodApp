package com.eman.fruitfreshness

import android.app.Application
import android.util.Log
import com.eman.fruitfreshness.data.AppContainer
import com.google.firebase.FirebaseApp

/**
 * Runs once when the app process starts.
 * Firebase is configured at build time by the google-services plugin using
 * app/google-services.json. The guard lets the app still build and open while
 * that file has not been added yet.
 */
class FruitFreshnessApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
            Log.d(TAG, "Firebase app: ${FirebaseApp.getInstance().name}")
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Firebase not configured. Add app/google-services.json.", e)
        }
        container = AppContainer(this)
    }

    private companion object {
        const val TAG = "FruitApp"
    }
}
