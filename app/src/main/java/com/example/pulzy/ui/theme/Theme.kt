package com.example.pulzy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PulzyColorScheme = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletSoft,
    onPrimaryContainer = Violet,
    secondary = Yellow,
    onSecondary = Ink,
    secondaryContainer = YellowSoft,
    onSecondaryContainer = YellowInk,
    tertiary = Green,
    onTertiary = Color.White,
    tertiaryContainer = GreenSoft,
    onTertiaryContainer = Green,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Cream,
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = TopbarLine,
    error = Red,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = Red
)

@Composable
fun PulzyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulzyColorScheme,
        typography = Typography,
        shapes = PulzyShapes,
        content = content
    )
}
