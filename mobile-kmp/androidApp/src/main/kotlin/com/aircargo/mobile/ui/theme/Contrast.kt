package com.aircargo.mobile.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Contraste según WCAG 2.1 (fórmula de luminancia relativa).
 *
 * Vive en el código de producción —no solo en el test— para que la galería y
 * cualquier revisión futura puedan recalcular el contraste de un par real sin
 * volver a implementar la fórmula.
 */
object Contrast {

    /** Umbral AA para texto normal y para texto grande (18 pt / 14 pt en negrita). */
    const val AA_NORMAL = 4.5
    const val AA_LARGE = 3.0

    /** Umbral AAA, usado por la revisión de la galería. */
    const val AAA_NORMAL = 7.0

    private fun channelLuminance(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(color: Color): Double =
        0.2126 * channelLuminance(color.red) +
            0.7152 * channelLuminance(color.green) +
            0.0722 * channelLuminance(color.blue)

    /** Ratio entre 1.0 (idénticos) y 21.0 (negro sobre blanco). */
    fun ratio(foreground: Color, background: Color): Double {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        val lighter = max(a, b)
        val darker = min(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun passesAA(foreground: Color, background: Color, largeText: Boolean = false): Boolean =
        ratio(foreground, background) >= if (largeText) AA_LARGE else AA_NORMAL
}
