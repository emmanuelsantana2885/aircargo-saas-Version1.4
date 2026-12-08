package com.aircargo.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.ui.theme.AirCargoRadii
import com.aircargo.mobile.ui.theme.Dimens

/**
 * Pad de firma — esqueleto de F02.
 *
 * Dibuja trazos con el dedo y avisa (`onSignedChange`) cuando hay algo escrito,
 * que es lo que necesita el formulario para habilitar el botón de guardar. La
 * exportación a imagen, el borrado por trazo y la firma sobre plantilla llegan
 * con la fase de recibos; aquí se fija la superficie común.
 */
@Composable
fun SignaturePad(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    onSignedChange: (Boolean) -> Unit = {},
) {
    val strokes = remember { mutableStateListOf<Path>() }
    var activeStroke by remember { mutableStateOf<Path?>(null) }
    var repaint by remember { mutableIntStateOf(0) }
    val ink = MaterialTheme.colorScheme.onSurface
    val hint = stringResource(R.string.signature_pad_hint)
    val clearLabel = stringResource(R.string.action_clear)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.space4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (label != null) {
                Text(text = label, style = MaterialTheme.typography.labelLarge)
            }
            TextButton(
                onClick = {
                    strokes.clear()
                    activeStroke = null
                    repaint++
                    onSignedChange(false)
                },
                enabled = enabled && strokes.isNotEmpty(),
                modifier = Modifier.heightIn(min = Dimens.minTouchTarget),
            ) {
                Text(clearLabel)
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                )
                .border(
                    width = Dimens.hairline,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = MaterialTheme.shapes.medium,
                )
                .padding(Dimens.space4)
                .semantics { contentDescription = label ?: hint }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { start ->
                            activeStroke = Path().apply { moveTo(start.x, start.y) }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activeStroke?.lineTo(change.position.x, change.position.y)
                            repaint++
                        },
                        onDragEnd = {
                            activeStroke?.let { strokes.add(it) }
                            activeStroke = null
                            repaint++
                            onSignedChange(strokes.isNotEmpty())
                        },
                        onDragCancel = {
                            activeStroke?.let { strokes.add(it) }
                            activeStroke = null
                            repaint++
                            onSignedChange(strokes.isNotEmpty())
                        },
                    )
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            repaint // fuerza el repintado del trazo en curso
            val style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            strokes.forEach { drawPath(it, color = ink, style = style) }
            activeStroke?.let { drawPath(it, color = ink, style = style) }
        }
        if (strokes.isEmpty()) {
            Text(
                text = hint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Alto sugerido del área de firma; compartido con la galería. */
internal val signaturePadHeight = 160.dp

/** Esquina común de la superficie de firma. */
internal val signaturePadRadius = AirCargoRadii.md

/** Trazo vacío para previews/gallery sin estado. */
internal fun emptySignatureStroke() = Path().apply { moveTo(Offset.Zero.x, Offset.Zero.y) }
