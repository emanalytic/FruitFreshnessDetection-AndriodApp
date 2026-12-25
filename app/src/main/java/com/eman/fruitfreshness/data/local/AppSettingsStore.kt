package com.eman.fruitfreshness.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Basic on-device app settings (SharedPreferences, no extra dependencies). */
class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("freshcheck_settings", Context.MODE_PRIVATE)
    private val _autoSync = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SYNC, true))
    val autoSync: StateFlow<Boolean> = _autoSync.asStateFlow()

    fun setAutoSync(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
        _autoSync.value = enabled
    }

    private companion object {
        const val KEY_AUTO_SYNC = "auto_sync"
    }
}
