package com.boosmap.controlviajes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CrimsonPrimary = Color(0xFFC62828)
val CrimsonDark = Color(0xFF8E0000)
val CrimsonSoft = Color(0xFFFFEBEE)
val SurfaceBg = Color(0xFFF6F6F8)
val CardWhite = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFF1A1A1E)
val TextSecondary = Color(0xFF5F6368)
val AmberBadge = Color(0xFFE65100)
val AmberContainer = Color(0xFFFFF3E0)
val GreenAction = Color(0xFF2E7D32)
val GreenContainer = Color(0xFFE8F5E9)
val BlueChart = Color(0xFF1565C0)

private val BoosterLightScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoft,
    onPrimaryContainer = CrimsonDark,
    secondary = Color(0xFF455A64),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECEFF1),
    onSecondaryContainer = Color(0xFF263238),
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF0F1F4),
    onSurfaceVariant = TextSecondary,
    error = Color(0xFFB00020),
    onError = Color.White,
    outline = Color(0xFFDADCE0)
)

@Composable
fun BoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BoosterLightScheme,
        content = content
    )
}
