package com.aircargo.mobile.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Tokens de color de la app.
 *
 * Regla de la fase F02: ningún `Color(0xFF…)` vive fuera de este archivo. Los
 * componentes y las pantallas consumen nombres semánticos (`MaterialTheme.colorScheme`
 * o [AirCargoColors]) para que un cambio de marca no obligue a tocar la UI.
 *
 * Los pares texto/fondo elegidos aquí están verificados a WCAG AA (>4.5:1 en
 * texto normal) por `DesignSystemContrastTest`.
 */
object AirCargoColors {

    // --- Marca -------------------------------------------------------------
    val Blue700 = Color(0xFF1D4ED8)
    val Blue600 = Color(0xFF2563EB)
    val Blue100 = Color(0xFFDBEAFE)
    val Blue900 = Color(0xFF1E3A8A)
    val Indigo100 = Color(0xFFE0E7FF)
    val Violet400 = Color(0xFFA78BFA)
    val Violet600 = Color(0xFF7C3AED)
    val Cyan500 = Color(0xFF06B6D4)

    // --- Neutros (claro) ---------------------------------------------------
    val Slate50 = Color(0xFFF8FAFC)
    val Slate100 = Color(0xFFF1F5F9)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate300 = Color(0xFFCBD5E1)
    val Slate400 = Color(0xFF94A3B8)
    val Slate500 = Color(0xFF64748B)
    val Slate600 = Color(0xFF475569)
    val Slate700 = Color(0xFF334155)
    val Slate800 = Color(0xFF1E293B)
    val Slate900 = Color(0xFF0F172A)
    val White = Color(0xFFFFFFFF)

    // --- Neutros (oscuro) --------------------------------------------------
    val Night900 = Color(0xFF0B1220)
    val Night800 = Color(0xFF111827)
    val Night700 = Color(0xFF1F2937)
    val Night600 = Color(0xFF475569)
    val NightText = Color(0xFFE2E8F0)
    val NightMuted = Color(0xFF94A3B8)

    // --- Estados (semántica de negocio) ------------------------------------
    // Cada familia es un par contenedor/texto con contraste AA en claro y oscuro.
    val Green50 = Color(0xFFECFDF5)
    val Green100 = Color(0xFFD1FAE5)
    val Green700 = Color(0xFF047857)
    val Green800 = Color(0xFF065F46)
    val Green300 = Color(0xFF6EE7B7)

    val Amber50 = Color(0xFFFFFBEB)
    val Amber100 = Color(0xFFFEF3C7)
    val Amber700 = Color(0xFFB45309)
    val Amber800 = Color(0xFF92400E)
    val Amber300 = Color(0xFFFCD34D)

    val Sky50 = Color(0xFFF0F9FF)
    val Sky100 = Color(0xFFE0F2FE)
    val Sky700 = Color(0xFF0369A1)
    val Sky300 = Color(0xFF7DD3FC)

    val Violet50 = Color(0xFFF5F3FF)
    val Violet100 = Color(0xFFEDE9FE)
    val Violet700 = Color(0xFF6D28D9)
    val Violet300 = Color(0xFFC4B5FD)

    val Rose50 = Color(0xFFFFF1F2)
    val Rose100 = Color(0xFFFFE4E6)
    val Rose700 = Color(0xFFBE123C)
    val Rose300 = Color(0xFFFDA4AF)

    val SlateTone50 = Color(0xFFF1F5F9)
    val SlateTone700 = Color(0xFF334155)
}

/**
 * Tono de un estado de negocio: fondo del chip, texto y acento (barra o punto).
 * [containerDark]/[contentDark] se usan con `isSystemInDarkTheme`.
 */
@Immutable
data class StatusTone(
    val container: Color,
    val content: Color,
    val accent: Color,
    val containerDark: Color,
    val contentDark: Color,
    val accentDark: Color,
) {
    fun containerFor(dark: Boolean): Color = if (dark) containerDark else container
    fun contentFor(dark: Boolean): Color = if (dark) contentDark else content
    fun accentFor(dark: Boolean): Color = if (dark) accentDark else accent
}

object AirCargoTones {
    val Neutral = StatusTone(
        container = AirCargoColors.SlateTone50,
        content = AirCargoColors.SlateTone700,
        accent = AirCargoColors.Slate400,
        containerDark = AirCargoColors.Night700,
        contentDark = AirCargoColors.NightText,
        accentDark = AirCargoColors.NightMuted,
    )
    val Positive = StatusTone(
        container = AirCargoColors.Green50,
        content = AirCargoColors.Green800,
        accent = AirCargoColors.Green700,
        containerDark = Color(0xFF063A2B),
        contentDark = AirCargoColors.Green300,
        accentDark = AirCargoColors.Green300,
    )
    val Warning = StatusTone(
        container = AirCargoColors.Amber50,
        content = AirCargoColors.Amber800,
        accent = AirCargoColors.Amber700,
        containerDark = Color(0xFF3D2A05),
        contentDark = AirCargoColors.Amber300,
        accentDark = AirCargoColors.Amber300,
    )
    val Info = StatusTone(
        container = AirCargoColors.Sky50,
        content = AirCargoColors.Sky700,
        accent = AirCargoColors.Sky700,
        containerDark = Color(0xFF082F49),
        contentDark = AirCargoColors.Sky300,
        accentDark = AirCargoColors.Sky300,
    )
    val Accent = StatusTone(
        container = AirCargoColors.Violet50,
        content = AirCargoColors.Violet700,
        accent = AirCargoColors.Violet600,
        containerDark = Color(0xFF2A1B4D),
        contentDark = AirCargoColors.Violet300,
        accentDark = AirCargoColors.Violet300,
    )
    val Critical = StatusTone(
        container = AirCargoColors.Rose50,
        content = AirCargoColors.Rose700,
        accent = AirCargoColors.Rose700,
        containerDark = Color(0xFF4C0519),
        contentDark = AirCargoColors.Rose300,
        accentDark = AirCargoColors.Rose300,
    )
}

internal val AirCargoLightColors = lightColorScheme(
    primary = AirCargoColors.Blue600,
    onPrimary = AirCargoColors.White,
    primaryContainer = AirCargoColors.Blue100,
    onPrimaryContainer = AirCargoColors.Blue900,
    secondary = AirCargoColors.Blue700,
    onSecondary = AirCargoColors.White,
    secondaryContainer = AirCargoColors.Indigo100,
    onSecondaryContainer = AirCargoColors.Blue900,
    tertiary = AirCargoColors.Violet600,
    onTertiary = AirCargoColors.White,
    background = AirCargoColors.Slate50,
    onBackground = AirCargoColors.Slate900,
    surface = AirCargoColors.White,
    onSurface = AirCargoColors.Slate900,
    surfaceVariant = AirCargoColors.Slate100,
    onSurfaceVariant = AirCargoColors.Slate600,
    outline = AirCargoColors.Slate400,
    outlineVariant = AirCargoColors.Slate200,
    error = Color(0xFFB91C1C),
    onError = AirCargoColors.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    scrim = Color(0x99000000),
)

internal val AirCargoDarkColors = darkColorScheme(
    primary = Color(0xFF7AA2F7),
    onPrimary = AirCargoColors.Night900,
    primaryContainer = AirCargoColors.Blue700,
    onPrimaryContainer = AirCargoColors.Blue100,
    secondary = AirCargoColors.Violet400,
    onSecondary = AirCargoColors.Night900,
    secondaryContainer = Color(0xFF3730A3),
    onSecondaryContainer = AirCargoColors.Indigo100,
    tertiary = AirCargoColors.Cyan500,
    onTertiary = AirCargoColors.Night900,
    background = AirCargoColors.Night900,
    onBackground = AirCargoColors.NightText,
    surface = AirCargoColors.Night800,
    onSurface = AirCargoColors.NightText,
    surfaceVariant = AirCargoColors.Night700,
    onSurfaceVariant = AirCargoColors.NightMuted,
    outline = AirCargoColors.Night600,
    outlineVariant = AirCargoColors.Night700,
    error = Color(0xFFF87171),
    onError = AirCargoColors.Night900,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    scrim = Color(0xCC000000),
)
