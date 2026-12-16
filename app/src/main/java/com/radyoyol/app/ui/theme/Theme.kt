package com.radyoyol.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF1D84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF123266),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF001F2E),
    background = Color(0xFF080D1A),
    onBackground = Color(0xFFF2F6FC),
    surface = Color(0xFF10192E),
    onSurface = Color(0xFFF2F6FC),
    surfaceVariant = Color(0xFF182542),
    onSurfaceVariant = Color(0xFF94A8C9),
    outline = Color(0xFF263B63),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = Color(0xFF001D4A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = Color(0xFFF3F7FC),
    onBackground = Color(0xFF0B1426),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1426),
    surfaceVariant = Color(0xFFE4ECF7),
    onSurfaceVariant = Color(0xFF4B5C78),
    outline = Color(0xFFC2D1E6),
)

@Composable
fun RadyoYolTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
