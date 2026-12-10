package com.boosmap.controlviajes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta sobria y legible: neutros oscuros dominantes + acento rojo contenido
val AccentBrand = Color(0xFFB83232)         // Rojo marca desaturado (~75%) para acentos clave
val AccentBrandDark = Color(0xFF8C2323)     // Tono profundo para texto sobre contenedores suaves
val AccentSoft = Color(0xFFFCF0F0)          // Tinte muy suave (nunca chillón)

val SlateDark = Color(0xFF1A2028)           // Carbón oscuro para tarjetas destacadas y anclas
val SurfaceBg = Color(0xFFF3F4F6)           // Fondo gris frío muy limpio
val CardWhite = Color(0xFFFFFFFF)           // Tarjetas blancas planas con borde fino
val SurfaceSubtle = Color(0xFFEBEEF2)       // Superficie secundaria para tiles/chips
val BorderSubtle = Color(0xFFD5DCE4)        // Borde definido y limpio

// Tipografía con contraste alto (legible al sol dentro del auto)
val TextPrimary = Color(0xFF111827)         // Casi negro (contraste >15:1)
val TextSecondary = Color(0xFF334155)       // Gris pizarra oscuro (contraste >9:1)
val TextMuted = Color(0xFF475569)           // Texto auxiliar bien legible (contraste >7:1)

// Semánticos refinados (nunca gris sobre color)
val AmberBadge = Color(0xFF9A3412)
val AmberContainer = Color(0xFFFFF4E6)
val GreenAction = Color(0xFF166534)
val GreenContainer = Color(0xFFECFDF3)
val BlueChart = Color(0xFF2B5B84)           // Azul pizarra sobrio para barras de viajes
val DeleteMuted = Color(0xFF64748B)         // Ícono eliminar discreto en filas

// Alias de compatibilidad interna
val CrimsonPrimary = AccentBrand
val CrimsonSoft = AccentSoft

private val BoosterLightScheme = lightColorScheme(
    primary = AccentBrand,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentBrandDark,
    secondary = SlateDark,
    onSecondary = Color.White,
    secondaryContainer = SurfaceSubtle,
    onSecondaryContainer = TextPrimary,
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    error = Color(0xFFB91C1C),
    onError = Color.White,
    outline = BorderSubtle
)

private val BoosterTypography = Typography(
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        color = TextPrimary
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextSecondary
    )
)

@Composable
fun BoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BoosterLightScheme,
        typography = BoosterTypography,
        content = content
    )
}
