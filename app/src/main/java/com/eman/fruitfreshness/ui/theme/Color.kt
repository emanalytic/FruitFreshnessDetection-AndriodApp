package com.eman.fruitfreshness.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val FreshGreen = Color(0xFF2F7D4F)
val FreshGreenDark = Color(0xFF1F5C39)
val RottenRed = Color(0xFFD65A4A)
val SoftAmber = Color(0xFFC48A3A)
val SurfaceTint = Color(0xFFF6FAF7)

val LightColorScheme = lightColorScheme(
    primary = FreshGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFE3),
    onPrimaryContainer = FreshGreenDark,
    secondary = Color(0xFF5E7A6A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F1EC),
    onSecondaryContainer = Color(0xFF294235),
    tertiary = SoftAmber,
    error = RottenRed,
    background = Color(0xFFF7FAF8),
    surface = Color(0xFFF7FAF8),
    surfaceVariant = Color(0xFFEEF4F0),
    onSurface = Color(0xFF1B2A22),
    onSurfaceVariant = Color(0xFF5B6A62),
    outline = Color(0xFFD5E2DA)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FCFA8),
    onPrimary = Color(0xFF083A23),
    primaryContainer = Color(0xFF24543A),
    onPrimaryContainer = Color(0xFFDCEFE3),
    secondary = Color(0xFFB7CCBF),
    onSecondary = Color(0xFF23362D),
    tertiary = Color(0xFFE7C48A),
    error = Color(0xFFF2A79D)
)
