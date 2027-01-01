package com.aevon.vflow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Colors = darkColorScheme(
    primary = Indigo,
    onPrimary = TextPrimary,
    primaryContainer = ButtonFill,
    onPrimaryContainer = TextPrimary,
    secondary = Violet,
    secondaryContainer = CardBackground,
    onSecondaryContainer = TextPrimary,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = CardBackground,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = BackgroundSecondary,
    surfaceContainerHigh = CardBackground,
    surfaceContainerHighest = CardBackground,
    error = ErrorRed,
)

@Composable
fun VFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Colors,
        typography = Typography,
        shapes = Shapes(medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(20.dp)),
        content = content,
    )
}