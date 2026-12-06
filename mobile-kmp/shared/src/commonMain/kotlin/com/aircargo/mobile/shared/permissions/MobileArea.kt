package com.aircargo.mobile.shared.permissions

enum class MobileArea {
    SCANNING,
    ULD,
    RECEIVING,
    FLIGHTS,
    BOOKINGS,
    AIR_WAYBILLS,
}

class PermissionPolicy(permissionCodes: Iterable<String>) {
    private val permissions = permissionCodes.toSet()

    fun canAccess(area: MobileArea): Boolean = when (area) {
        MobileArea.SCANNING -> permissions.any {
            it in setOf("CAN_SCAN_ULD", "CAN_CREATE_ULD", "CAN_UPDATE_ULD", "CAN_DELETE_ULD")
        }

        MobileArea.ULD -> permissions.any {
            it in setOf("CAN_READ_ULD", "CAN_CREATE_ULD", "CAN_UPDATE_ULD", "CAN_DELETE_ULD")
        }

        MobileArea.RECEIVING -> "CAN_CREATE_RECEIPT" in permissions
        MobileArea.FLIGHTS -> "CAN_READ_FLIGHT" in permissions
        MobileArea.BOOKINGS -> "CAN_READ_BOOKING" in permissions
        MobileArea.AIR_WAYBILLS -> "CAN_READ_MAWB" in permissions
    }

    fun availableAreas(): List<MobileArea> = MobileArea.entries.filter(::canAccess)
}