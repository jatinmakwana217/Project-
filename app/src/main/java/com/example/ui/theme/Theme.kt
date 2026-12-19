package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CamLayerDarkColorScheme = darkColorScheme(
    primary = ViewfinderCyan,
    onPrimary = StudioObsidian,
    primaryContainer = ViewfinderCyanContainer,
    onPrimaryContainer = ViewfinderCyanOnContainer,
    secondary = SignalRed,
    onSecondary = TextPrimary,
    secondaryContainer = SignalRedContainer,
    onSecondaryContainer = SignalRedOnContainer,
    tertiary = AmberHighlight,
    onTertiary = StudioObsidian,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = TextPrimary,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = ColorExtensions.surfaceHighest,
    outline = OutlineSubtle,
    outlineVariant = StudioBorder,
    error = SignalRed,
    onError = TextPrimary
)

private object ColorExtensions {
    val surfaceHighest = androidx.compose.ui.graphics.Color(0xFF2F3745)
}

val CamLayerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CamLayerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CamLayerDarkColorScheme,
        typography = CamLayerTypography,
        shapes = CamLayerShapes,
        content = content
    )
}
