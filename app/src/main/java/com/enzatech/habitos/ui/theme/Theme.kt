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
fun HabitOSTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val scheme = if (darkTheme) darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkBackground,
        background = DarkBackground,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
    ) else lightColorScheme(
        primary = LightPrimary,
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
