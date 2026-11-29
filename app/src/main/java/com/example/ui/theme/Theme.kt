package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IslandColorScheme = darkColorScheme(
    primary = MdDarkPrimary,
    onPrimary = MdDarkOnPrimary,
    secondary = MdDarkSecondary,
    onSecondary = MdDarkOnSecondary,
    tertiary = MdDarkTertiary,
    background = MdDarkBackground,
    surface = MdDarkSurface,
    onSurface = MdDarkOnSurface,
    surfaceVariant = MdDarkSurfaceVariant,
    onSurfaceVariant = MdDarkOnSurfaceVariant
)

val IslandShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(40.dp)
)

@Composable
fun IslandOSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IslandColorScheme,
        typography = IslandTypography,
        shapes = IslandShapes,
        content = content
    )
}
