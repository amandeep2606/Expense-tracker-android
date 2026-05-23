package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = ElectricTeal,
    onPrimary = SlateDark,
    primaryContainer = DeepBlueOverlay,
    onPrimaryContainer = ElectricTeal,
    secondary = EmeraldNeon,
    onSecondary = SlateDark,
    tertiary = LavenderGlow,
    onTertiary = SlateDark,
    background = OnyxBlack,
    onBackground = SmoothWhite,
    surface = SlateDark,
    onSurface = SmoothWhite,
    surfaceVariant = SlateMedium,
    onSurfaceVariant = SmoothWhite,
    secondaryContainer = SlateMedium,
    onSecondaryContainer = EmeraldNeon,
    error = HotRed,
    onError = SmoothWhite
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Set default to false (Light Theme layout)
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
