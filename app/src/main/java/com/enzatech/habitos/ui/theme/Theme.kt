package com.enzatech.habitos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalHabitOSColors = staticCompositionLocalOf { LightHabitOSColors }

@Composable
fun HabitOSTheme(darkTheme: Boolean = isSystemInDarkTheme(), accentKey: String = "INDIGO", content: @Composable () -> Unit) {
    val accent = when (accentKey) {
        "TEAL" -> androidx.compose.ui.graphics.Color(0xFF168C86)
        "ROSE" -> androidx.compose.ui.graphics.Color(0xFFC45F82)
        "AMBER" -> androidx.compose.ui.graphics.Color(0xFFB98522)
        "SAGE" -> androidx.compose.ui.graphics.Color(0xFF548A68)
        "SLATE" -> androidx.compose.ui.graphics.Color(0xFF64748B)
        else -> if (darkTheme) DarkPrimary else LightPrimary
    }
    val activeAccent = if (darkTheme && accentKey != "INDIGO") accent.copy(red = (accent.red + .22f).coerceAtMost(1f), green = (accent.green + .22f).coerceAtMost(1f), blue = (accent.blue + .22f).coerceAtMost(1f)) else accent
    val scheme = if (darkTheme) darkColorScheme(
        primary = activeAccent,
        onPrimary = DarkBackground,
        background = DarkBackground,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
    ) else lightColorScheme(
        primary = activeAccent,
        onPrimary = LightSurface,
        background = LightBackground,
        surface = LightSurface,
        onSurface = LightOnSurface,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
    )
    CompositionLocalProvider(LocalHabitOSColors provides if (darkTheme) DarkHabitOSColors else LightHabitOSColors) {
        MaterialTheme(colorScheme = scheme, typography = HabitTypography, shapes = HabitShapes, content = content)
    }
}
