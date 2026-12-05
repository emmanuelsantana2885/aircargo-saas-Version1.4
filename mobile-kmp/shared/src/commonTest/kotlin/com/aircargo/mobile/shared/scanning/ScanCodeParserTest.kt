package com.aircargo.mobile.shared.scanning

import kotlin.test.Test
import kotlin.test.assertEquals

class ScanCodeParserTest {
    @Test
    fun detectsUldAndSealCodesBeforeAirWaybills() {
        assertEquals(ScanCodeType.ULD, classifyScanCode(" pmc-12345 "))
        assertEquals(ScanCodeType.SEAL, classifyScanCode("SC-AB1234"))
        assertEquals(ScanCodeType.SEAL, classifyScanCode("seal 1234"))
        assertEquals(ScanCodeType.AIR_WAYBILL, classifyScanCode("406-05444320"))
        assertEquals(ScanCodeType.AIR_WAYBILL, classifyScanCode("HAWB-56789"))
        assertEquals(ScanCodeType.UNKNOWN, classifyScanCode("?"))
    }
}