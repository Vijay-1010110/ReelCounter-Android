package com.reelcounter.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import com.reelcounter.app.domain.model.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkAccent,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkTextPrimary,
    secondary = EmeraldDarkAccent,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = CoralAccent
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldAccent,
    onPrimary = LightSurface,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightTextPrimary,
    secondary = EmeraldAccent,
    onSecondary = LightSurface,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = CoralAccent
)

private val WarmColorScheme = lightColorScheme(
    primary = EmeraldAccent,
    onPrimary = WarmSurface,
    primaryContainer = WarmSurfaceVariant,
    onPrimaryContainer = WarmTextPrimary,
    secondary = EmeraldAccent,
    onSecondary = WarmSurface,
    background = WarmBackground,
    onBackground = WarmTextPrimary,
    surface = WarmSurface,
    onSurface = WarmTextPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmTextSecondary,
    outline = WarmBorder,
    outlineVariant = WarmBorder,
    error = CoralAccent
)

val LocalIsDarkTheme = compositionLocalOf { false }

@Composable
fun AppThemeMode.isDarkActive(): Boolean = when (this) {
    AppThemeMode.CLEAN_LIGHT, AppThemeMode.WARM_PAPER -> false
    AppThemeMode.MIDNIGHT_DARK -> true
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun ReelCounterTheme(
    themeMode: AppThemeMode = AppThemeMode.CLEAN_LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.CLEAN_LIGHT, AppThemeMode.WARM_PAPER -> false
        AppThemeMode.MIDNIGHT_DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }
    val colorScheme = when {
        isDark -> DarkColorScheme
        themeMode == AppThemeMode.WARM_PAPER -> WarmColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
