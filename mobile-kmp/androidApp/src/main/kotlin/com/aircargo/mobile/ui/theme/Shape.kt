package com.aircargo.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Formas (F02). Radios pensados para una tablet: esquinas suaves sin llegar a
 * pastilla, salvo en chips y badges que sí son completamente redondeados.
 */
object AirCargoRadii {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val pill = 999.dp
}

internal val AirCargoShapes = Shapes(
    extraSmall = RoundedCornerShape(AirCargoRadii.xs),
    small = RoundedCornerShape(AirCargoRadii.sm),
    medium = RoundedCornerShape(AirCargoRadii.md),
    large = RoundedCornerShape(AirCargoRadii.lg),
    extraLarge = RoundedCornerShape(AirCargoRadii.xl),
)
