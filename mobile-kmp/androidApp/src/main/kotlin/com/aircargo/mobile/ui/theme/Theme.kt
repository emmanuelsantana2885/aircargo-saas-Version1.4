package com.aircargo.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Modo oscuro activo. Los componentes que eligen tonos de estado lo consultan
 * aquí en vez de `isSystemInDarkTheme()` para que la galería (que fuerza un
 * modo) y las pantallas se comporten igual.
 */
val LocalAirCargoDark = staticCompositionLocalOf { false }

@Composable
fun AirCargoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAirCargoDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) AirCargoDarkColors else AirCargoLightColors,
            typography = AirCargoTypography,
            shapes = AirCargoShapes,
            content = content,
        )
    }
}
