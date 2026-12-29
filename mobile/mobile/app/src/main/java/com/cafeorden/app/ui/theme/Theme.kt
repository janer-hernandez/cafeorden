package com.cafeorden.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = CafePrimary,
    secondary = CafeSecondary,
    tertiary = CafeAccent,
    background = CafeBackground,
    surface = CafeSurface,
    onPrimary = CafeOnPrimary,
    onBackground = CafeTextPrimary,
    onSurface = CafeTextPrimary
)

@Composable
fun CafeOrdenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
