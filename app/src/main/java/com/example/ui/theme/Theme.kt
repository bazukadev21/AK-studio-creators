package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalAntiLagMode = compositionLocalOf { false }

private val ForgeDarkColorScheme = darkColorScheme(
    primary = ForgeAmber,
    onPrimary = ObsidianBackground,
    primaryContainer = ForgeAmberContainer,
    onPrimaryContainer = ForgeAmberOnContainer,
    secondary = StudioCyan,
    onSecondary = ObsidianBackground,
    secondaryContainer = StudioCyanContainer,
    onSecondaryContainer = StudioCyanOnContainer,
    tertiary = StudioViolet,
    onTertiary = ObsidianBackground,
    tertiaryContainer = StudioVioletContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = CarbonSurfaceVariant,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = HighestSurface,
    outline = BorderStrong,
    outlineVariant = BorderSubtle,
    error = StatusError,
    onError = ObsidianBackground,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError,
)

val ForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ForgeCreativeTheme(
    content: @Composable () -> Unit,
) {
    // FORGE CREATIVE commits intentionally to its dark minimalist studio aesthetic
    MaterialTheme(
        colorScheme = ForgeDarkColorScheme,
        typography = ForgeTypography,
        shapes = ForgeShapes,
        content = content,
    )
}
