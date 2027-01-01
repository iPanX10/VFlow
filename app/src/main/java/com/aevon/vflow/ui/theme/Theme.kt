package com.aevon.vflow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Colors = darkColorScheme(
    primary = ButtonFill,
    onPrimary = TextPrimary,
    primaryContainer = ButtonFill.copy(alpha = 0.22f),
    onPrimaryContainer = TextPrimary,
    secondary = Indigo,
    onSecondary = TextPrimary,
    secondaryContainer = CardBackground,
    onSecondaryContainer = TextPrimary,
    tertiary = Success,
    onTertiary = Background,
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
    onError = TextPrimary,
    errorContainer = ErrorRed.copy(alpha = 0.18f),
    onErrorContainer = ErrorRed,
    outline = TextSecondary.copy(alpha = 0.55f),
    outlineVariant = TextSecondary.copy(alpha = 0.22f),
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
