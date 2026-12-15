// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta.ui

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alinus.despierta.R

val NeonPurple = Color(0xFFB026FF)
val NeonGreen = Color(0xFF39FF14)
val NeonOrange = Color(0xFFFF9F1C)
val NeonBlue = Color(0xFF00E5FF)
val NeonWhite = Color(0xFFF3F0FF)
val DeepBackground = Color(0xFF0B0614)

private val DisplayFont = FontFamily(Font(R.font.orbitron))
private val BodyFont = FontFamily(Font(R.font.space_grotesk))

private val NeonTypography = Typography(
    displayLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = BodyFont),
    bodyMedium = TextStyle(fontFamily = BodyFont),
    bodySmall = TextStyle(fontFamily = BodyFont),
    labelLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = BodyFont)
)

private val NeonColors = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0x3DB026FF),
    onPrimaryContainer = NeonWhite,
    secondary = NeonGreen,
    onSecondary = DeepBackground,
    secondaryContainer = Color(0x2E39FF14),
    onSecondaryContainer = NeonWhite,
    tertiary = NeonOrange,
    onTertiary = DeepBackground,
    background = DeepBackground,
    onBackground = NeonWhite,
    surface = Color(0x24FFFFFF),
    onSurface = NeonWhite,
    surfaceVariant = Color(0x18FFFFFF),
    onSurfaceVariant = Color(0xFFC9C2DA),
    outline = Color(0x66FFFFFF),
    error = Color(0xFFFF4D6D)
)

@Composable
fun DespiertaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonColors,
        typography = NeonTypography,
        content = content
    )
}

/** Fondo neón difuminado: se coloca detrás del contenido. */
@Composable
fun NeonBackdrop() {
    val blur: Modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(80.dp)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxSize(0.62f)
                .then(blur)
                .backgroundRadial(NeonPurple.copy(alpha = 0.30f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxSize(0.55f)
                .then(blur)
                .backgroundRadial(NeonBlue.copy(alpha = 0.24f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxSize(0.7f)
                .then(blur)
                .backgroundRadial(NeonGreen.copy(alpha = 0.20f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxSize(0.35f)
                .then(blur)
                .backgroundRadial(NeonOrange.copy(alpha = 0.18f))
        )
    }
}

private fun Modifier.backgroundRadial(color: Color): Modifier =
    this.then(
        drawBehind {
            drawCircle(
                brush = Brush.radialGradient(listOf(color, Color.Transparent)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.75f
            )
        }
    )
