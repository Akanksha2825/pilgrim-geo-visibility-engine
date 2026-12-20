package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Indigo600,
    onPrimary = PureWhite,
    primaryContainer = Indigo50,
    onPrimaryContainer = Indigo600,
    secondary = Blue600,
    onSecondary = PureWhite,
    secondaryContainer = Sky100,
    onSecondaryContainer = Navy900,
    tertiary = Purple600,
    onTertiary = PureWhite,
    tertiaryContainer = Purple100,
    onTertiaryContainer = Purple600,
    background = Slate50,
    onBackground = Navy900,
    surface = PureWhite,
    onSurface = Navy900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate300,
    error = Rose600,
    onError = PureWhite,
    errorContainer = Rose100,
    onErrorContainer = Rose600,
)

private val DarkColorScheme = darkColorScheme(
    primary = Indigo500,
    onPrimary = PureWhite,
    primaryContainer = Navy800,
    onPrimaryContainer = Indigo100,
    secondary = Sky400,
    onSecondary = Navy950,
    secondaryContainer = Navy800,
    onSecondaryContainer = Sky100,
    tertiary = Purple500,
    onTertiary = PureWhite,
    tertiaryContainer = Navy800,
    onTertiaryContainer = Purple100,
    background = Navy900,
    onBackground = Slate50,
    surface = Navy850,
    onSurface = Slate50,
    surfaceVariant = Navy800,
    onSurfaceVariant = Slate400,
    outline = Navy700,
    outlineVariant = Navy800,
    error = Rose500,
    onError = PureWhite,
)

private val PilgrimShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PilgrimGeoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PilgrimShapes,
        content = content
    )
}
