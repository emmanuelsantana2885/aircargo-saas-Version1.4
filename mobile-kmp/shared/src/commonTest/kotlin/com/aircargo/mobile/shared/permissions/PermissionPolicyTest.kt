package com.aircargo.mobile.shared.permissions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionPolicyTest {
    @Test
    fun missingPermissionsFailClosed() {
        val policy = PermissionPolicy(emptyList())

        assertTrue(policy.availableAreas().isEmpty())
        assertFalse(policy.canAccess(MobileArea.SCANNING))
        assertFalse(policy.canAccess(MobileArea.RECEIVING))
    }

    @Test
    fun operationsCanScanButCannotCaptureReceipts() {
        val policy = PermissionPolicy(listOf("CAN_SCAN_ULD", "CAN_READ_FLIGHT", "CAN_READ_MAWB"))

        assertEquals(
            listOf(MobileArea.SCANNING, MobileArea.FLIGHTS, MobileArea.AIR_WAYBILLS),
            policy.availableAreas(),
        )
        assertFalse(policy.canAccess(MobileArea.RECEIVING))
        assertFalse(policy.canAccess(MobileArea.BOOKINGS))
    }

    @Test
    fun warehouseAssistantCanCaptureReceiptsButCannotScan() {
        val policy = PermissionPolicy(listOf("CAN_CREATE_RECEIPT", "CAN_READ_RECEIPT"))

        assertEquals(listOf(MobileArea.RECEIVING), policy.availableAreas())
        assertFalse(policy.canAccess(MobileArea.SCANNING))
    }

    @Test
    fun broaderUldWritePermissionAllowsScanWhenBackendAllowsIt() {
        val policy = PermissionPolicy(listOf("CAN_CREATE_ULD"))

        assertTrue(policy.canAccess(MobileArea.SCANNING))
    }
}