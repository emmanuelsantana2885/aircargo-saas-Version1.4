package com.aircargo.mobile.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verificación estática del DoD «contraste AA en texto principal y secundario».
 *
 * Corre en la JVM, sin emulador: recorre los tokens reales del tema en claro y
 * oscuro y falla si un par texto/fondo baja de 4.5:1. Si mañana alguien cambia
 * un color del tema, este test lo detiene antes de que llegue a la tablet.
 */
class DesignSystemContrastTest {

    private val schemes = mapOf(
        "claro" to AirCargoLightColors,
        "oscuro" to AirCargoDarkColors,
    )

    @Test
    fun `la formula de contraste coincide con los valores de referencia WCAG`() {
        assertEquals(21.0, Contrast.ratio(Color.White, Color.Black), 0.01)
        assertEquals(1.0, Contrast.ratio(Color.White, Color.White), 0.01)
        assertEquals(Contrast.ratio(Color.Black, Color.White), Contrast.ratio(Color.White, Color.Black), 0.001)
    }

    @Test
    fun `texto principal sobre fondo y superficie cumple AA en ambos modos`() {
        schemes.forEach { (mode, scheme) ->
            assertAa("$mode: onBackground/background", scheme.onBackground, scheme.background)
            assertAa("$mode: onSurface/surface", scheme.onSurface, scheme.surface)
        }
    }

    @Test
    fun `texto secundario cumple AA en ambos modos`() {
        schemes.forEach { (mode, scheme) ->
            assertAa("$mode: onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface)
            assertAa("$mode: onSurfaceVariant/surfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant)
            assertAa("$mode: outline sobre superficie", scheme.outline, scheme.surface, allowLargeText = true)
        }
    }

    @Test
    fun `color de marca y error conservan contraste sobre su contenido`() {
        schemes.forEach { (mode, scheme) ->
            assertAa("$mode: onPrimary/primary", scheme.onPrimary, scheme.primary)
            assertAa("$mode: onSecondary/secondary", scheme.onSecondary, scheme.secondary)
            assertAa("$mode: onError/error", scheme.onError, scheme.error)
            assertAa("$mode: onErrorContainer/errorContainer", scheme.onErrorContainer, scheme.errorContainer)
        }
    }

    @Test
    fun `cada tono de estado cumple AA en claro y oscuro`() {
        val tones = listOf(
            "Neutral" to AirCargoTones.Neutral,
            "Positive" to AirCargoTones.Positive,
            "Warning" to AirCargoTones.Warning,
            "Info" to AirCargoTones.Info,
            "Accent" to AirCargoTones.Accent,
            "Critical" to AirCargoTones.Critical,
        )
        tones.forEach { (name, tone) ->
            assertAa("$name (claro)", tone.contentFor(false), tone.containerFor(false))
            assertAa("$name (oscuro)", tone.contentFor(true), tone.containerFor(true))
        }
    }

    private fun assertAa(label: String, foreground: Color, background: Color, allowLargeText: Boolean = false) {
        val ratio = Contrast.ratio(foreground, background)
        val threshold = if (allowLargeText) Contrast.AA_LARGE else Contrast.AA_NORMAL
        assertTrue(
            "$label = ${"%.2f".format(ratio)}:1, por debajo del mínimo $threshold:1",
            ratio >= threshold,
        )
    }
}
