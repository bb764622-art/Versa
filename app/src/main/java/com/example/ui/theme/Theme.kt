package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VersaDarkColorScheme = darkColorScheme(
    primary = VersaYellow,
    onPrimary = VersaObsidian,
    primaryContainer = VersaYellowContainer,
    onPrimaryContainer = VersaOnYellowContainer,
    secondary = VersaWhite,
    onSecondary = VersaObsidian,
    secondaryContainer = VersaSurfaceHighest,
    onSecondaryContainer = VersaWhite,
    tertiary = VersaEmerald,
    onTertiary = VersaObsidian,
    tertiaryContainer = VersaEmeraldContainer,
    onTertiaryContainer = VersaEmerald,
    background = VersaObsidian,
    onBackground = VersaWhite,
    surface = VersaCharcoal,
    onSurface = VersaWhite,
    surfaceVariant = VersaSurfaceElevated,
    onSurfaceVariant = VersaSilver,
    surfaceContainerLowest = VersaObsidian,
    surfaceContainerLow = VersaCharcoal,
    surfaceContainer = VersaSurfaceElevated,
    surfaceContainerHigh = VersaSurfaceHighest,
    surfaceContainerHighest = VersaSurfaceHighest,
    outline = VersaOutline,
    outlineVariant = VersaOutlineSubtle,
    error = VersaRed,
    onError = VersaObsidian,
    errorContainer = VersaRedContainer,
    onErrorContainer = VersaRed
)

val VersaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VersaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VersaDarkColorScheme,
        typography = VersaTypography,
        shapes = VersaShapes,
        content = content
    )
}
