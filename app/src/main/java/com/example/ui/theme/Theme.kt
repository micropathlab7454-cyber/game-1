package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkFantasyColorScheme = darkColorScheme(
    primary = BloodRed,
    onPrimary = Color.White,
    primaryContainer = DarkCrimson,
    onPrimaryContainer = Color.White,
    secondary = GoldAccent,
    onSecondary = ShadowBlack,
    tertiary = RiftPurple,
    background = BaseBackground,
    onBackground = Color.White,
    surface = Slate900,
    onSurface = Color(0xFFF1F5F9), // slate-100
    surfaceVariant = Slate800,
    onSurfaceVariant = Color.White,
    error = Color(0xFFEF4444)
)

@Composable
fun ShadowWarriorTheme(
    content: @Composable () -> Unit
) {
    // Force dark fantasy colors for immersive gaming atmosphere
    MaterialTheme(
        colorScheme = DarkFantasyColorScheme,
        typography = Typography,
        content = content
    )
}
