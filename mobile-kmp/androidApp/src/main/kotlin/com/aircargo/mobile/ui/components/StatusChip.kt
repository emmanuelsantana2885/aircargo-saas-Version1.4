package com.aircargo.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.ui.theme.AirCargoRadii
import com.aircargo.mobile.ui.theme.AirCargoTones
import com.aircargo.mobile.ui.theme.Dimens
import com.aircargo.mobile.ui.theme.LocalAirCargoDark
import com.aircargo.mobile.ui.theme.StatusTone

/**
 * Chip de estado de negocio.
 *
 * Cubre todos los valores de [BusinessStatus] (ULD, MAWB, recibo y cola de
 * sincronización) porque delega en [StatusCatalog]. [compact] deja solo el
 * punto y el texto, para tablas densas.
 */
@Composable
fun StatusChip(
    status: BusinessStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    label: String? = null,
) {
    val visual = StatusCatalog.visualOf(status)
    StatusChip(
        text = label ?: stringResource(status.labelRes),
        tone = visual.tone,
        icon = if (compact) null else visual.icon,
        modifier = modifier,
        compact = compact,
    )
}

/**
 * Chip con tono explícito. Se usa cuando el estado viene del backend como texto
 * libre y no está en el catálogo: se muestra en neutro con el texto tal cual en
 * lugar de inventar un color.
 */
@Composable
fun StatusChip(
    text: String,
    tone: StatusTone = AirCargoTones.Neutral,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val dark = LocalAirCargoDark.current
    val container = tone.containerFor(dark)
    val content = tone.contentFor(dark)
    val accent = tone.accentFor(dark)
    Surface(
        modifier = modifier.semantics { contentDescription = text },
        shape = RoundedCornerShape(AirCargoRadii.pill),
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) Dimens.space8 else Dimens.space12,
                vertical = Dimens.space4,
            ),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(Dimens.iconSmall))
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accent, CircleShape),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = content,
            )
        }
    }
}
