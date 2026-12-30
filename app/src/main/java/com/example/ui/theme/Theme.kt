package com.example.ui.theme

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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val LightStudioColorScheme = lightColorScheme(
    primary = StudioLightPrimary,
    onPrimary = StudioLightOnPrimary,
    primaryContainer = StudioLightPrimaryContainer,
    onPrimaryContainer = StudioLightOnPrimaryContainer,
    secondary = StudioLightSecondary,
    onSecondary = StudioLightOnPrimary,
    secondaryContainer = StudioLightSecondaryContainer,
    onSecondaryContainer = StudioLightOnSecondaryContainer,
    tertiary = StudioLightTertiary,
    onTertiary = StudioLightOnPrimary,
    tertiaryContainer = StudioLightTertiaryContainer,
    onTertiaryContainer = StudioLightOnTertiaryContainer,
    background = StudioLightBackground,
    onBackground = StudioLightOnSurface,
    surface = StudioLightSurface,
    onSurface = StudioLightOnSurface,
    surfaceVariant = StudioLightSurfaceVariant,
    onSurfaceVariant = StudioLightOnSurfaceVariant,
    surfaceContainerLowest = StudioLightSurface,
    surfaceContainerLow = StudioLightSurface,
    surfaceContainer = StudioLightSurfaceVariant,
    surfaceContainerHigh = StudioLightSurfaceHigh,
    surfaceContainerHighest = StudioLightSurfaceHigh,
    outline = StudioLightOutline,
    outlineVariant = StudioLightOutlineVariant,
    error = StudioLightError,
    onError = StudioLightOnPrimary,
    errorContainer = StudioLightErrorContainer,
    onErrorContainer = StudioLightOnErrorContainer
)

private val DarkStudioColorScheme = darkColorScheme(
    primary = StudioDarkPrimary,
    onPrimary = StudioDarkOnPrimary,
    primaryContainer = StudioDarkPrimaryContainer,
    onPrimaryContainer = StudioDarkOnPrimaryContainer,
    secondary = StudioDarkSecondary,
    onSecondary = StudioDarkOnPrimary,
    secondaryContainer = StudioDarkSecondaryContainer,
    onSecondaryContainer = StudioDarkOnSecondaryContainer,
    tertiary = StudioDarkTertiary,
    onTertiary = StudioDarkOnPrimary,
    tertiaryContainer = StudioDarkTertiaryContainer,
    onTertiaryContainer = StudioDarkOnTertiaryContainer,
    background = StudioDarkBackground,
    onBackground = StudioDarkOnSurface,
    surface = StudioDarkSurface,
    onSurface = StudioDarkOnSurface,
    surfaceVariant = StudioDarkSurfaceVariant,
    onSurfaceVariant = StudioDarkOnSurfaceVariant,
    surfaceContainerLowest = StudioDarkBackground,
    surfaceContainerLow = StudioDarkSurfaceLow,
    surfaceContainer = StudioDarkSurface,
    surfaceContainerHigh = StudioDarkSurfaceVariant,
    surfaceContainerHighest = StudioDarkSurfaceVariant,
    outline = StudioDarkOutline,
    outlineVariant = StudioDarkOutlineVariant,
    error = StudioDarkError,
    onError = StudioDarkOnPrimary,
    errorContainer = StudioDarkErrorContainer,
    onErrorContainer = StudioDarkOnErrorContainer
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalIsStudioDark = staticCompositionLocalOf { false }

@Composable
fun GoogleAiPulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkStudioColorScheme else LightStudioColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalIsStudioDark provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudioTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
