package com.aircargo.mobile.shared.scanning

import kotlinx.serialization.Serializable

/**
 * Working snapshot of the ULD currently being scanned, tracked between steps.
 *
 * This is the shared shape the controller and [ScanContextStore] persist across
 * the ULD → seal → piece workflow:
 * - on the ULD step, a local-first creation snapshot has [localUldId] and a
 *   null [serverUldId];
 * - once the seal is captured and the outbox action is accepted, [createActionId]
 *   or [sealActionId] is set;
 * - once the server confirms the ULD creation, [serverUldId] is resolved;
 * - pieces are only scanned after [sealNumber] is set.
 */
@Serializable
data class ActiveScanUld(
    /** Local temporary id used by the device until the server returns the real ULD id. */
    val localUldId: String? = null,

    /** Server ULD id, null until the creation action is confirmed. */
    val serverUldId: String? = null,

    /** ULD number captured from the barcode. */
    val uldNumber: String = "",

    /** Three-letter ULD type code (uppercase). */
    val uldType: String = "",

    /** Flight this ULD is being built for, once a flight is selected. */
    val flightId: String? = null,

    /** Seal number, once the seal barcode is recorded. */
    val sealNumber: String? = null,

    /** Outbox action id for the ULD creation that has not yet been confirmed by the server. */
    val createActionId: String? = null,

    /** Outbox action id for the seal update, once a seal has been queued. */
    val sealActionId: String? = null,
) {
    /**
     * Next step of the guided scan flow once this ULD is selected.
     *
     * If the seal has not been recorded yet, the workflow stays on the seal step.
     * Otherwise pieces can be scanned.
     */
    val nextStep: ScanStep
        get() = if (sealNumber.isNullOrBlank()) ScanStep.SEAL else ScanStep.PIECE
}
