package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils

private val DarkColorScheme = darkColorScheme(
    primary = ElectricIndigoDark,
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF2E335A),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = NeonCyanDark,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF133E48),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = AmberGoldLight,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF5A3008),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = ChronosDarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = ChronosDarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = ChronosDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF070A12),
    surfaceContainerLow = Color(0xFF0F1422),
    surfaceContainer = ChronosDarkSurface,
    surfaceContainerHigh = ChronosDarkSurfaceVariant,
    surfaceContainerHighest = ChronosDarkSurfaceHigh,
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B)
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE2FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = NeonCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7EEF8),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDE68A),
    onTertiaryContainer = Color(0xFF451A03),
    background = ChronosLightBg,
    onBackground = Color(0xFF0B1120),
    surface = ChronosLightSurface,
    onSurface = Color(0xFF0B1120),
    surfaceVariant = ChronosLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF3E4C63),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFE9EEF5),
    surfaceContainerHigh = ChronosLightSurfaceVariant,
    surfaceContainerHighest = ChronosLightSurfaceHigh,
    outline = Color(0xFF7B8BA3),
    outlineVariant = Color(0xFFB8C4D6),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

/**
 * True when the active MaterialTheme uses a light color scheme.
 */
val isChronosLightTheme: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background.luminance() > 0.5f

/**
 * Ensures neon/vivid category accent colors remain rich, saturated, and easily legible
 * against light surfaces while preserving their exact original glow in dark mode.
 */
@Composable
@ReadOnlyComposable
fun Color.readableOnSurface(): Color {
    if (!isChronosLightTheme) return this
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(this.toArgb(), hsl)
    // Clamp lightness to <= 0.37f and keep rich saturation for crisp contrast on white cards
    hsl[1] = (hsl[1] * 1.05f).coerceAtMost(0.92f)
    hsl[2] = hsl[2].coerceAtMost(0.37f)
    return Color(ColorUtils.HSLToColor(hsl))
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep Chronos' distinctive styling consistent
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
