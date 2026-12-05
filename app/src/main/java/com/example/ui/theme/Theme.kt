package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OmegaLightColorScheme = lightColorScheme(
    primary = OmegaTeal,
    onPrimary = Color.White,
    primaryContainer = OmegaTealSoft,
    onPrimaryContainer = OmegaTealDark,
    secondary = OmegaTealAccent,
    onSecondary = Color.White,
    secondaryContainer = StatusProcessingBg,
    onSecondaryContainer = StatusProcessingText,
    tertiary = StatusReadyText,
    onTertiary = Color.White,
    tertiaryContainer = StatusReadyBg,
    onTertiaryContainer = StatusReadyText,
    background = OmegaBackground,
    onBackground = OmegaTextPrimary,
    surface = OmegaSurface,
    onSurface = OmegaTextPrimary,
    surfaceVariant = OmegaTealSoft,
    onSurfaceVariant = OmegaTextSecondary,
    outline = OmegaCardBorder,
    outlineVariant = OmegaCardBorder,
    error = OmegaDanger,
    onError = Color.White,
    errorContainer = OmegaDangerContainer,
    onErrorContainer = OmegaDanger,
)

private val OmegaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun KasirOmegaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OmegaLightColorScheme,
        typography = OmegaTypography,
        shapes = OmegaShapes,
        content = content,
    )
}
