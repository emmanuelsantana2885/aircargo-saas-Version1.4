package com.aircargo.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aircargo.mobile.R
import com.aircargo.mobile.ui.theme.AirCargoTypeScale
import com.aircargo.mobile.ui.theme.Dimens

/**
 * Insignia de sincronización: estado de la cola y cuántos elementos hay en él.
 *
 * Cuando no queda nada pendiente no se pinta un "0": se oculta, porque una
 * insignia permanente de "todo bien" acaba ignorándose.
 */
@Composable
fun SyncBadge(
    status: BusinessStatus,
    count: Int,
    modifier: Modifier = Modifier,
    hideWhenEmpty: Boolean = true,
) {
    if (hideWhenEmpty && count <= 0 && status == BusinessStatus.SYNC_SYNCED) return

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip(status = status, compact = true)
        if (count > 0) {
            Text(
                text = stringResource(R.string.sync_badge_count, count),
                style = AirCargoTypeScale.dataMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Estado del badge a partir de los contadores de la cola. */
fun syncStatusFor(pending: Int, inProgress: Int, rejected: Int, needsReview: Int): BusinessStatus = when {
    needsReview > 0 -> BusinessStatus.SYNC_NEEDS_RECONCILIATION
    rejected > 0 -> BusinessStatus.SYNC_REJECTED
    inProgress > 0 -> BusinessStatus.SYNC_IN_PROGRESS
    pending > 0 -> BusinessStatus.SYNC_PENDING
    else -> BusinessStatus.SYNC_SYNCED
}
