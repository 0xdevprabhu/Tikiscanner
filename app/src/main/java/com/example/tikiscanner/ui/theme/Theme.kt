package com.example.tikiscanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalReducedMotion = staticCompositionLocalOf { false }

private val TikiLightColorScheme = lightColorScheme(
    primary = LightTikiPalette.neonBlue,
    onPrimary = Color.White,
    secondary = LightTikiPalette.electricCyan,
    onSecondary = Color.White,
    tertiary = LightTikiPalette.softPurple,
    onTertiary = Color.White,
    background = LightTikiPalette.deepMidnight,
    onBackground = LightTikiPalette.textPrimary,
    surface = LightTikiPalette.secondaryBackground,
    onSurface = LightTikiPalette.textPrimary,
    surfaceVariant = LightTikiPalette.elevatedSurface,
    onSurfaceVariant = LightTikiPalette.textSecondary,
    error = LightTikiPalette.signalWeak,
    onError = Color.White,
    outline = LightTikiPalette.glassBorder,
    outlineVariant = LightTikiPalette.hairlineDivider
)

private val TikiDarkColorScheme = darkColorScheme(
    primary = DarkTikiPalette.electricCyan,
    onPrimary = DarkTikiPalette.deepMidnight,
    secondary = DarkTikiPalette.neonBlue,
    onSecondary = DarkTikiPalette.textPrimary,
    tertiary = DarkTikiPalette.softPurple,
    onTertiary = DarkTikiPalette.textPrimary,
    background = DarkTikiPalette.deepMidnight,
    onBackground = DarkTikiPalette.textPrimary,
    surface = DarkTikiPalette.secondaryBackground,
    onSurface = DarkTikiPalette.textPrimary,
    surfaceVariant = DarkTikiPalette.elevatedSurface,
    onSurfaceVariant = DarkTikiPalette.textSecondary,
    error = DarkTikiPalette.signalWeak,
    onError = DarkTikiPalette.textPrimary,
    outline = DarkTikiPalette.glassBorder,
    outlineVariant = DarkTikiPalette.hairlineDivider
)

@Composable
fun isThemeDark(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun TikiscannerTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = isThemeDark(themeMode)
    val palette = if (useDark) DarkTikiPalette else LightTikiPalette
    val colorScheme = if (useDark) TikiDarkColorScheme else TikiLightColorScheme

    CompositionLocalProvider(
        LocalTikiColors provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TikiTypography,
            content = content
        )
    }
}
