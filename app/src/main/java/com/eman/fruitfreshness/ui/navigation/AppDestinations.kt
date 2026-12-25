package com.eman.fruitfreshness.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector

/** All navigation routes used by the app. */
object AppRoute {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val CAMERA = "camera"
    const val GALLERY = "gallery"
    const val RESULT = "result"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val HELP = "help"
    const val ADMIN = "admin"
}

/** Main Consumer tabs shown in the bottom bar. */
/** Main tabs shown in the bottom bar. */
enum class AppTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(AppRoute.HOME, "Home", Icons.Default.Home),
    HISTORY(AppRoute.HISTORY, "History", Icons.Default.History),
    STATS(AppRoute.STATS, "Insights", Icons.Default.BarChart),
    HELP(AppRoute.HELP, "Help", Icons.AutoMirrored.Filled.Help)
}
