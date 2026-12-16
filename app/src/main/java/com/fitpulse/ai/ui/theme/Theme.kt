package com.fitpulse.ai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode { DARK, LIGHT, SYSTEM }

data class FitPulseExtendedColors(
    val bgMain: Color,
    val bgSecondary: Color,
    val card: Color,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val success: Color = FitPulseSuccess,
    val warning: Color = FitPulseWarning,
    val error: Color = FitPulseError,
    val info: Color = FitPulseInfo,
    val isDark: Boolean
)

val LocalFitPulseColors = staticCompositionLocalOf {
    FitPulseExtendedColors(
        bgMain = FitPulseBgDark,
        bgSecondary = FitPulseBgSecondaryDark,
        card = FitPulseCardDark,
        accent = FitPulseAccent,
        onAccent = FitPulseBgDark,
        textPrimary = FitPulseTextPrimaryDark,
        textSecondary = FitPulseTextSecondaryDark,
        border = FitPulseBorderDark,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = FitPulseAccent,
    onPrimary = FitPulseBgDark,
    primaryContainer = Color(0xFF28381A),
    onPrimaryContainer = FitPulseAccent,
    secondary = FitPulseInfo,
    onSecondary = FitPulseBgDark,
    secondaryContainer = Color(0xFF28381A),
    onSecondaryContainer = FitPulseAccent,
    background = FitPulseBgDark,
    onBackground = FitPulseTextPrimaryDark,
    surface = FitPulseBgSecondaryDark,
    onSurface = FitPulseTextPrimaryDark,
    surfaceVariant = FitPulseCardDark,
    onSurfaceVariant = FitPulseTextSecondaryDark,
    outline = FitPulseBorderDark,
    error = FitPulseError,
    onError = FitPulseBgDark
)

private val LightColorScheme = lightColorScheme(
    primary = FitPulseAccentLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F8C4),
    onPrimaryContainer = Color(0xFF1F3800),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F8C4),
    onSecondaryContainer = Color(0xFF1F3800),
    background = FitPulseBgLight,
    onBackground = FitPulseTextPrimaryLight,
    surface = FitPulseBgSecondaryLight,
    onSurface = FitPulseTextPrimaryLight,
    surfaceVariant = FitPulseCardLight,
    onSurfaceVariant = FitPulseTextSecondaryLight,
    outline = FitPulseBorderLight,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val FitPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FitPulseTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) {
        FitPulseExtendedColors(
            bgMain = FitPulseBgDark,
            bgSecondary = FitPulseBgSecondaryDark,
            card = FitPulseCardDark,
            accent = FitPulseAccent,
            onAccent = FitPulseBgDark,
            textPrimary = FitPulseTextPrimaryDark,
            textSecondary = FitPulseTextSecondaryDark,
            border = FitPulseBorderDark,
            isDark = true
        )
    } else {
        FitPulseExtendedColors(
            bgMain = FitPulseBgLight,
            bgSecondary = FitPulseBgSecondaryLight,
            card = FitPulseCardLight,
            accent = FitPulseAccentLight,
            onAccent = Color.White,
            textPrimary = FitPulseTextPrimaryLight,
            textSecondary = FitPulseTextSecondaryLight,
            border = FitPulseBorderLight,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = extendedColors.bgMain.toArgb()
                window.navigationBarColor = extendedColors.bgSecondary.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalFitPulseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FitPulseTypography,
            shapes = FitPulseShapes,
            content = content
        )
    }
}

object FitPulseColors {
    val current: FitPulseExtendedColors
        @Composable get() = LocalFitPulseColors.current
}
