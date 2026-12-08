package com.aircargo.mobile.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.aircargo.mobile.ui.theme.AirCargoTypeScale
import com.aircargo.mobile.ui.theme.Dimens

/**
 * Campo numérico de bodega: acepta cifras con un separador decimal y muestra
 * la unidad (kg, lbs, pcs) sin que el operador la escriba. Filtra la entrada en
 * vez de validarla después, que es donde se pierden los teclados numéricos.
 */
@Composable
fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    allowDecimal: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = sanitize(raw, allowDecimal)
            if (filtered != value) onValueChange(filtered)
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        isError = isError,
        singleLine = true,
        label = { Text(label) },
        suffix = unit?.let { { Text(it, style = MaterialTheme.typography.labelMedium) } },
        supportingText = supportingText?.let { { Text(it) } },
        textStyle = AirCargoTypeScale.dataMedium,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = imeAction,
        ),
        shape = MaterialTheme.shapes.small,
        minLines = 1,
    )
}

/**
 * Deja pasar solo dígitos y, si se permite, un único punto decimal. Se acepta
 * la coma como separador porque muchos teclados en español la producen, y se
 * normaliza a punto para no depender del locale del backend.
 */
internal fun sanitize(raw: String, allowDecimal: Boolean): String {
    val normalized = raw.replace(',', '.')
    val builder = StringBuilder()
    var seenDot = false
    for (character in normalized) {
        when {
            character.isDigit() -> builder.append(character)
            allowDecimal && character == '.' && !seenDot -> {
                seenDot = true
                builder.append(character)
            }
        }
    }
    return builder.toString()
}

/** Alto mínimo táctil expuesto para que la galería verifique el DoD. */
val numericFieldMinHeight = Dimens.fieldMinHeight
