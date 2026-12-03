package com.alinus.despierta.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFB34313),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF3F0F00),
    secondary = Color(0xFF3E6B4C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6EFD8),
    onSecondaryContainer = Color(0xFF0A2411),
    surface = Color(0xFFFFF8F4),
    surfaceVariant = Color(0xFFF3E3DA),
    background = Color(0xFFFFF8F4)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB493),
    onPrimary = Color(0xFF531E05),
    primaryContainer = Color(0xFF75300E),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFA6CFAB),
    onSecondary = Color(0xFF0D2A15),
    secondaryContainer = Color(0xFF254E31),
    onSecondaryContainer = Color(0xFFD6EFD8),
    surface = Color(0xFF1F1A18),
    surfaceVariant = Color(0xFF332823),
    background = Color(0xFF1F1A18)
)

@Composable
fun DespiertaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
