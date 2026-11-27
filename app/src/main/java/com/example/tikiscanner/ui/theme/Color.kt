package com.example.tikiscanner.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

@Immutable
data class TikiColorPalette(
    val isLight: Boolean,
    val deepMidnight: Color,
    val secondaryBackground: Color,
    val elevatedSurface: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorder: Color,
    val hairlineDivider: Color,
    val cardShadow: Color,
    val electricCyan: Color,
    val neonBlue: Color,
    val softPurple: Color,
    val signalStrong: Color,
    val signalMedium: Color,
    val signalWeak: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val navDockTop: Color,
    val navDockBottom: Color,
    val canvasBackground: Color,
    val floorWall: Color
)

val LightTikiPalette = TikiColorPalette(
    isLight = true,
    deepMidnight = Color(0xFFF6F8FF),
    secondaryBackground = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFEDF2FF),
    glassFillTop = Color(0xF5FFFFFF),
    glassFillBottom = Color(0xE8F8FAFF),
    glassBorder = Color(0x223867F5),
    hairlineDivider = Color(0x14182238),
    cardShadow = Color(0x143867F5),
    electricCyan = Color(0xFF18C8D9),
    neonBlue = Color(0xFF3867F5),
    softPurple = Color(0xFF8B6CF6),
    signalStrong = Color(0xFF38C995),
    signalMedium = Color(0xFFFFB86B),
    signalWeak = Color(0xFFF25C6E),
    textPrimary = Color(0xFF182238),
    textSecondary = Color(0xFF718096),
    textMuted = Color(0xFF94A3B8),
    navDockTop = Color(0xF5FFFFFF),
    navDockBottom = Color(0xF2F3F6FF),
    canvasBackground = Color(0xFFF0F4FF),
    floorWall = Color(0xFF9FB0D1)
)

val DarkTikiPalette = TikiColorPalette(
    isLight = false,
    deepMidnight = Color(0xFF080B12),
    secondaryBackground = Color(0xFF101622),
    elevatedSurface = Color(0xFF151E2D),
    glassFillTop = Color(0xD9172133),
    glassFillBottom = Color(0xCC101622),
    glassBorder = Color(0x26FFFFFF),
    hairlineDivider = Color(0x14FFFFFF),
    cardShadow = Color(0x33000000),
    electricCyan = Color(0xFF20D9F2),
    neonBlue = Color(0xFF3987FF),
    softPurple = Color(0xFF9875FF),
    signalStrong = Color(0xFF29E69A),
    signalMedium = Color(0xFFFFC857),
    signalWeak = Color(0xFFFF5C70),
    textPrimary = Color(0xFFF4F7FC),
    textSecondary = Color(0xFF8995A8),
    textMuted = Color(0xFF586579),
    navDockTop = Color(0xEB131B2B),
    navDockBottom = Color(0xF50B101A),
    canvasBackground = Color(0xFF0A0F1A),
    floorWall = Color(0xFF2D3C57)
)

val LocalTikiColors = staticCompositionLocalOf { LightTikiPalette }

object TikiColors {
    val current: TikiColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTikiColors.current

    val isLight: Boolean
        @Composable @ReadOnlyComposable get() = current.isLight

    val DeepMidnight: Color
        @Composable @ReadOnlyComposable get() = current.deepMidnight

    val SecondaryBackground: Color
        @Composable @ReadOnlyComposable get() = current.secondaryBackground

    val ElevatedSurface: Color
        @Composable @ReadOnlyComposable get() = current.elevatedSurface

    val GlassBorder: Color
        @Composable @ReadOnlyComposable get() = current.glassBorder

    val HairlineDivider: Color
        @Composable @ReadOnlyComposable get() = current.hairlineDivider

    val ElectricCyan: Color
        @Composable @ReadOnlyComposable get() = current.electricCyan

    val NeonBlue: Color
        @Composable @ReadOnlyComposable get() = current.neonBlue

    val SoftPurple: Color
        @Composable @ReadOnlyComposable get() = current.softPurple

    val SignalStrong: Color
        @Composable @ReadOnlyComposable get() = current.signalStrong

    val SignalMedium: Color
        @Composable @ReadOnlyComposable get() = current.signalMedium

    val SignalWeak: Color
        @Composable @ReadOnlyComposable get() = current.signalWeak

    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = current.textPrimary

    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = current.textSecondary

    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = current.textMuted
}
