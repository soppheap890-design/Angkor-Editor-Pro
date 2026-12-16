package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AngkorColorScheme = darkColorScheme(
    primary = AngkorRed,
    onPrimary = AngkorWhite,
    primaryContainer = AngkorRedContainer,
    onPrimaryContainer = AngkorWhite,
    secondary = AngkorBlue,
    onSecondary = AngkorWhite,
    secondaryContainer = AngkorBlueContainer,
    onSecondaryContainer = AngkorWhite,
    tertiary = AngkorEmerald,
    background = AngkorBlack,
    onBackground = AngkorWhite,
    surface = AngkorGlassSurface,
    onSurface = AngkorWhite,
    surfaceVariant = AngkorGlassElevated,
    onSurfaceVariant = AngkorTextSecondary,
    outline = AngkorGlassStroke
)

val AngkorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AngkorEditorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AngkorColorScheme,
        typography = AngkorTypography,
        shapes = AngkorShapes,
        content = content
    )
}
