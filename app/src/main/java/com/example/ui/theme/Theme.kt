package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClawDarkColorScheme = darkColorScheme(
    primary = ClawRed,
    onPrimary = ClawWhite,
    primaryContainer = ClawRedContainer,
    onPrimaryContainer = ClawRedBright,
    secondary = ClawSurfaceHighest,
    onSecondary = ClawWhite,
    secondaryContainer = ClawSurfaceHigh,
    onSecondaryContainer = ClawTextSecondary,
    tertiary = TelemetryOriginalCenter,
    onTertiary = ClawBlack,
    background = ClawBlack,
    onBackground = ClawWhite,
    surface = ClawObsidian,
    onSurface = ClawWhite,
    surfaceVariant = ClawSurface,
    onSurfaceVariant = ClawTextSecondary,
    surfaceContainerLowest = ClawBlack,
    surfaceContainerLow = ClawObsidian,
    surfaceContainer = ClawSurface,
    surfaceContainerHigh = ClawSurfaceHigh,
    surfaceContainerHighest = ClawSurfaceHighest,
    outline = ClawBorderStrong,
    outlineVariant = ClawBorder,
    error = ClawRedBright,
    onError = ClawBlack
)

val ClawShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ClawLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClawDarkColorScheme,
        typography = ClawLabTypography,
        shapes = ClawShapes,
        content = content
    )
}
