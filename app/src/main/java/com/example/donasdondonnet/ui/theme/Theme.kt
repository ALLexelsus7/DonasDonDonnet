package com.example.donasdondonnet.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.donasdondonnet.domain.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = DonutDarkPrimary,
    onPrimary = DonutDarkOnPrimary,
    primaryContainer = DonutDarkPrimaryContainer,
    onPrimaryContainer = DonutDarkOnPrimaryContainer,
    secondary = DonutDarkSecondary,
    onSecondary = DonutDarkOnSecondary,
    secondaryContainer = DonutDarkSecondaryContainer,
    onSecondaryContainer = DonutDarkOnSecondaryContainer,
    tertiary = DonutDarkTertiary,
    onTertiary = DonutDarkOnTertiary,
    tertiaryContainer = DonutDarkTertiaryContainer,
    onTertiaryContainer = DonutDarkOnTertiaryContainer,
    background = DonutDarkBackground,
    onBackground = DonutDarkOnBackground,
    surface = DonutDarkSurface,
    onSurface = DonutDarkOnSurface,
    surfaceVariant = DonutDarkSurfaceVariant,
    onSurfaceVariant = DonutDarkOnSurfaceVariant,
    surfaceContainer = DonutDarkSurfaceVariant,
    surfaceContainerHigh = DonutDarkSurfaceContainerHigh,
    outline = DonutDarkOutline,
    outlineVariant = DonutDarkOutlineVariant,
    error = DonutDarkError,
    onError = DonutDarkOnError,
    errorContainer = DonutDarkErrorContainer,
    onErrorContainer = DonutDarkOnErrorContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = DonutPrimary,
    onPrimary = DonutOnPrimary,
    primaryContainer = DonutPrimaryContainer,
    onPrimaryContainer = DonutOnPrimaryContainer,
    secondary = DonutSecondary,
    onSecondary = DonutOnSecondary,
    secondaryContainer = DonutSecondaryContainer,
    onSecondaryContainer = DonutOnSecondaryContainer,
    tertiary = DonutTertiary,
    onTertiary = DonutOnTertiary,
    tertiaryContainer = DonutTertiaryContainer,
    onTertiaryContainer = DonutOnTertiaryContainer,
    background = DonutBackground,
    onBackground = DonutOnBackground,
    surface = DonutSurface,
    onSurface = DonutOnSurface,
    surfaceVariant = DonutSurfaceVariant,
    onSurfaceVariant = DonutOnSurfaceVariant,
    outline = DonutOutline,
    outlineVariant = DonutOutlineVariant,
    error = DonutError,
    onError = DonutOnError,
    errorContainer = DonutErrorContainer,
    onErrorContainer = DonutOnErrorContainer,
)

@Composable
fun DonasDonDonnetTheme(
    themeMode: ThemeMode,
    isAmbientDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO_LUX -> isAmbientDark
    }
    DonasDonDonnetTheme(
        darkTheme = useDarkTheme,
        content = content,
    )
}

@Composable
fun DonasDonDonnetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DonasShapes,
        content = content,
    )
}
