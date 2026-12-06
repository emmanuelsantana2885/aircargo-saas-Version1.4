package com.aircargo.mobile.shared.scanning

import kotlinx.serialization.Serializable

/** Minimal flight summary used by the scanning workflow. */
@Serializable
data class FlightSummary(
    val id: String = "",
    val number: String = "",
    val airlineId: String = "",
    val airlineName: String = "",
    val origin: String = "",
    val destination: String = "",
    val departureTime: String = "",
    val arrivalTime: String? = null,
) {
    /** Compact label for pickers: `UPS 0403 · SDQ→MIA`. */
    val displayName: String
        get() = buildString {
            if (airlineName.isNotBlank()) append(airlineName).append(' ')
            append(number.ifBlank { id.take(8) })
            if (origin.isNotBlank() || destination.isNotBlank()) {
                append(" · ").append(origin.ifBlank { "?" }).append('→').append(destination.ifBlank { "?" })
            }
        }
}
