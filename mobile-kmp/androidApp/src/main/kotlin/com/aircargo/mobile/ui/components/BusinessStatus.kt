package com.aircargo.mobile.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlightLand
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aircargo.mobile.R
import com.aircargo.mobile.ui.theme.AirCargoTones
import com.aircargo.mobile.ui.theme.StatusTone

/** Familia a la que pertenece un estado (sirve para agrupar y para los tests). */
enum class StatusFamily { ULD, MAWB, RECEIPT, SYNC }

/**
 * Todos los estados de negocio que la app pinta con [StatusChip].
 *
 * Si aparece un estado nuevo en el backend hay que añadirlo aquí: el test
 * `StatusCatalogTest` recorre el enum y exige etiqueta y tono para cada valor,
 * así que un estado sin representación rompe el build en vez de salir en gris
 * en la tablet.
 */
enum class BusinessStatus(
    val family: StatusFamily,
    @StringRes val labelRes: Int,
) {
    // ULD
    ULD_OPEN(StatusFamily.ULD, R.string.status_uld_open),
    ULD_BUILT(StatusFamily.ULD, R.string.status_uld_built),
    ULD_SEALED(StatusFamily.ULD, R.string.status_uld_sealed),
    ULD_LOADED(StatusFamily.ULD, R.string.status_uld_loaded),
    ULD_OFFLOADED(StatusFamily.ULD, R.string.status_uld_offloaded),
    ULD_LEFT_BEHIND(StatusFamily.ULD, R.string.status_uld_left_behind),

    // MAWB
    MAWB_BOOKED(StatusFamily.MAWB, R.string.status_mawb_booked),
    MAWB_RECEIVED(StatusFamily.MAWB, R.string.status_mawb_received),
    MAWB_MANIFESTED(StatusFamily.MAWB, R.string.status_mawb_manifested),
    MAWB_DEPARTED(StatusFamily.MAWB, R.string.status_mawb_departed),
    MAWB_ARRIVED(StatusFamily.MAWB, R.string.status_mawb_arrived),

    // Recibo de bodega
    RECEIPT_DRAFT(StatusFamily.RECEIPT, R.string.status_receipt_draft),
    RECEIPT_EMITTED(StatusFamily.RECEIPT, R.string.status_receipt_emitted),

    // Cola offline
    SYNC_PENDING(StatusFamily.SYNC, R.string.sync_status_pending),
    SYNC_IN_PROGRESS(StatusFamily.SYNC, R.string.sync_status_in_progress),
    SYNC_SYNCED(StatusFamily.SYNC, R.string.sync_status_synced),
    SYNC_REJECTED(StatusFamily.SYNC, R.string.sync_status_rejected),
    SYNC_NEEDS_RECONCILIATION(StatusFamily.SYNC, R.string.sync_status_needs_reconciliation),
}

/** Representación visual de un estado. */
data class StatusVisual(
    val tone: StatusTone,
    val icon: ImageVector,
    /** Color del punto cuando el chip se usa en modo compacto. */
    val dotFallback: Color = Color.Unspecified,
)

object StatusCatalog {

    fun visualOf(status: BusinessStatus): StatusVisual = when (status) {
        BusinessStatus.ULD_OPEN -> StatusVisual(AirCargoTones.Neutral, Icons.Outlined.LockOpen)
        BusinessStatus.ULD_BUILT -> StatusVisual(AirCargoTones.Info, Icons.Outlined.Inventory2)
        BusinessStatus.ULD_SEALED -> StatusVisual(AirCargoTones.Accent, Icons.Outlined.Lock)
        BusinessStatus.ULD_LOADED -> StatusVisual(AirCargoTones.Positive, Icons.Outlined.CheckCircle)
        BusinessStatus.ULD_OFFLOADED -> StatusVisual(AirCargoTones.Warning, Icons.Outlined.Archive)
        BusinessStatus.ULD_LEFT_BEHIND -> StatusVisual(AirCargoTones.Critical, Icons.Outlined.Warning)

        BusinessStatus.MAWB_BOOKED -> StatusVisual(AirCargoTones.Neutral, Icons.Outlined.Schedule)
        BusinessStatus.MAWB_RECEIVED -> StatusVisual(AirCargoTones.Info, Icons.Outlined.MoveToInbox)
        BusinessStatus.MAWB_MANIFESTED -> StatusVisual(AirCargoTones.Accent, Icons.Outlined.EditNote)
        BusinessStatus.MAWB_DEPARTED -> StatusVisual(AirCargoTones.Positive, Icons.Outlined.FlightTakeoff)
        BusinessStatus.MAWB_ARRIVED -> StatusVisual(AirCargoTones.Info, Icons.Outlined.FlightLand)

        BusinessStatus.RECEIPT_DRAFT -> StatusVisual(AirCargoTones.Warning, Icons.Outlined.EditNote)
        BusinessStatus.RECEIPT_EMITTED -> StatusVisual(AirCargoTones.Positive, Icons.Outlined.CheckCircle)

        BusinessStatus.SYNC_PENDING -> StatusVisual(AirCargoTones.Warning, Icons.Outlined.HourglassEmpty)
        BusinessStatus.SYNC_IN_PROGRESS -> StatusVisual(AirCargoTones.Info, Icons.Outlined.Sync)
        BusinessStatus.SYNC_SYNCED -> StatusVisual(AirCargoTones.Positive, Icons.Outlined.CheckCircle)
        BusinessStatus.SYNC_REJECTED -> StatusVisual(AirCargoTones.Critical, Icons.Outlined.Cancel)
        BusinessStatus.SYNC_NEEDS_RECONCILIATION ->
            StatusVisual(AirCargoTones.Critical, Icons.Outlined.ErrorOutline)
    }

    /** Todos los estados de una familia, en el orden del enum. */
    fun byFamily(family: StatusFamily): List<BusinessStatus> =
        BusinessStatus.entries.filter { it.family == family }

    /**
     * Traduce el estado que llega del backend (texto en mayúsculas) al catálogo.
     * Devuelve `null` para textos desconocidos: la UI decide entonces mostrar
     * el texto crudo en tono neutro en vez de inventarse un color.
     */
    fun parse(raw: String?): BusinessStatus? {
        val normalized = raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return null
        return BusinessStatus.entries.firstOrNull { it.name == normalized }
    }
}
