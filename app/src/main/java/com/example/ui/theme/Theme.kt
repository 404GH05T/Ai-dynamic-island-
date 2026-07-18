package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NothingDarkColorScheme = darkColorScheme(
    primary = PureWhite,
    secondary = TextSecondary,
    tertiary = NothingRed,
    background = AmoledBlack,
    surface = DarkSlate,
    onPrimary = AmoledBlack,
    onSecondary = PureWhite,
    onBackground = PureWhite,
    onSurface = PureWhite,
    surfaceVariant = GlassWhite,
    outline = GlassBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force amoled-rich dark mode
    dynamicColor: Boolean = false, // Preserve brand Nothing OS scheme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NothingDarkColorScheme,
        typography = Typography,
        content = content
    )
}

