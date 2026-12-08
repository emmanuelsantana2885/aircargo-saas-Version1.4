package com.aircargo.mobile.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aircargo.mobile.R
import com.aircargo.mobile.ui.theme.AirCargoTones
import com.aircargo.mobile.ui.theme.Dimens
import com.aircargo.mobile.ui.theme.LocalAirCargoDark

/**
 * Banda de "sin conexión". Se queda visible todo el tiempo que la app está
 * offline: en esta app las escrituras se encolan, y el operador tiene que saber
 * que lo que ve puede no ser el estado del servidor.
 */
@Composable
fun OfflineBanner(
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.app_offline_banner),
) {
    val dark = LocalAirCargoDark.current
    val tone = AirCargoTones.Warning
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tone.containerFor(dark),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = Dimens.space16,
                vertical = Dimens.space12,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = tone.contentFor(dark),
                modifier = Modifier.size(Dimens.icon),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tone.contentFor(dark),
                modifier = Modifier.padding(start = Dimens.space12),
            )
        }
    }
}
