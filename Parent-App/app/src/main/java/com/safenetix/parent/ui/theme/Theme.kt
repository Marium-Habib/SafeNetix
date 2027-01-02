package com.safenetix.parent.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SafeNetixColors = lightColorScheme(
    primary = Navy,
    onPrimary = White,
    secondary = IceBlue,
    onSecondary = Navy,
    tertiary = Blue,
    onTertiary = White,
    background = Background,
    onBackground = Navy,
    surface = White,
    onSurface = Navy,
    surfaceVariant = IceBlue,
    onSurfaceVariant = Slate,
    outline = Border,
    error = Red
)

private val SafeNetixShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SafeNetixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SafeNetixColors,
        typography = Typography,
        shapes = SafeNetixShapes,
        content = content
    )
}