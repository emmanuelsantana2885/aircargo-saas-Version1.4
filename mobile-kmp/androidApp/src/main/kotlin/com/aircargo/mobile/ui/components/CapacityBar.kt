package com.aircargo.mobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.ui.theme.AirCargoTypeScale
import com.aircargo.mobile.ui.theme.AirCargoTones
import com.aircargo.mobile.ui.theme.Dimens
import com.aircargo.mobile.ui.theme.LocalAirCargoDark
import kotlin.math.roundToInt

/**
 * Barra de ocupación (volumen del ULD, payload del vuelo, piezas recibidas).
 *
 * El color no es decorativo: por debajo del umbral de aviso usa el acento
 * normal, entre aviso y 100 % avisa en ámbar y por encima de 100 % marca el
 * exceso en rojo. La barra nunca se dibuja más allá de 1.0 — el número sí dice
 * la verdad cuando hay sobrecarga.
 */
@Composable
fun CapacityBar(
    label: String,
    used: Float,
    total: Float,
    modifier: Modifier = Modifier,
    unit: String = "",
    warnAt: Float = 0.9f,
) {
    val dark = LocalAirCargoDark.current
    val fraction = if (total <= 0f) 0f else (used / total).coerceAtLeast(0f)
    val animated by animateFloatAsState(targetValue = fraction.coerceAtMost(1f), label = "capacity")

    val tone = when {
        fraction > 1f -> AirCargoTones.Critical
        fraction >= warnAt -> AirCargoTones.Warning
        else -> AirCargoTones.Positive
    }
    val color = tone.accentFor(dark)
    val percent = (fraction * 100).roundToInt()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = buildString {
                    append(formatNumber(used))
                    if (unit.isNotEmpty()) append(" $unit")
                    append(" / ")
                    append(formatNumber(total))
                    if (unit.isNotEmpty()) append(" $unit")
                    append(" · ")
                    append(percent)
                    append('%')
                },
                style = AirCargoTypeScale.dataMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$label $percent%" },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

/** Enteros sin decimales, un decimal cuando el valor lo necesita. */
internal fun formatNumber(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format("%.1f", value)
