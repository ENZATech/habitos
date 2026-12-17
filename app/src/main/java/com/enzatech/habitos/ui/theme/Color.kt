package com.enzatech.habitos.ui.theme

import androidx.compose.ui.graphics.Color

val LightBackground = Color(0xFFF6F4EF)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF232733)
val LightOnSurfaceVariant = Color(0xFF5E6472)
val LightPrimary = Color(0xFF4F5FC9)
val LightOutline = Color(0xFFD9D5CA)
val LightTrack = Color(0xFFE6E2D8)
val HabitSuccess = Color(0xFF4FAE87)
val HabitWarning = Color(0xFFE9A93B)
val HabitNowMarker = Color(0xFFE8694F)

val DarkBackground = Color(0xFF12151C)
val DarkSurface = Color(0xFF1B202B)
val DarkOnSurface = Color(0xFFECEEF4)
val DarkOnSurfaceVariant = Color(0xFFA3A9B8)
val DarkPrimary = Color(0xFF8E9BFF)
val DarkOutline = Color(0xFF2C3340)
val DarkTrack = Color(0xFF2C3340)

data class HabitOSColors(
    val nowMarker: Color,
    val success: Color,
    val warning: Color,
    val outline: Color,
    val track: Color,
)

val LightHabitOSColors = HabitOSColors(HabitNowMarker, HabitSuccess, HabitWarning, LightOutline, LightTrack)
val DarkHabitOSColors = HabitOSColors(Color(0xFFF08A73), Color(0xFF6BC7A1), Color(0xFFF0BC62), DarkOutline, DarkTrack)
