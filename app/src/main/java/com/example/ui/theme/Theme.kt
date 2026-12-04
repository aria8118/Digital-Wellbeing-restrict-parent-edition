package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DigitalWellbeingDarkColorScheme = darkColorScheme(
    primary = DwPillContainer,
    onPrimary = DwOnPill,
    primaryContainer = DwSurfaceCardElevated,
    onPrimaryContainer = DwTextPrimary,
    secondary = DwAccentSubtle,
    onSecondary = DwOnPill,
    secondaryContainer = DwSurfaceCard,
    onSecondaryContainer = DwTextPrimary,
    background = DwBackground,
    onBackground = DwTextPrimary,
    surface = DwBackground,
    onSurface = DwTextPrimary,
    surfaceVariant = DwSurfaceCard,
    onSurfaceVariant = DwTextSecondary,
    surfaceContainer = DwSurfaceCard,
    surfaceContainerHigh = DwSurfaceCardElevated,
    surfaceContainerLow = DwTopBarSurface,
    surfaceContainerLowest = DwDetailsBackground,
    outline = DwOutlineSubtle,
    outlineVariant = DwDivider,
    error = DwErrorRed,
    onError = DwOnPill,
)

@Composable
fun DigitalWellbeingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DigitalWellbeingDarkColorScheme,
        typography = Typography,
        content = content
    )
}
