package com.aircargo.mobile.shared.wire

import com.aircargo.mobile.shared.scanning.ScanLookup
import com.aircargo.mobile.shared.scanning.ScanPieceResult
import com.aircargo.mobile.shared.warehouse.CommodityType
import com.aircargo.mobile.shared.warehouse.MawbSummary
import com.aircargo.mobile.shared.warehouse.Uld
import com.aircargo.mobile.shared.warehouse.UldStatus
import com.aircargo.mobile.shared.warehouse.UldType
import com.aircargo.mobile.shared.warehouse.WarehouseReceipt
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WireContractsTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun scanLookupDecodesBackendPayloadAndIgnoresUnknownKeys() {
        val payload = """
            {
              "type": "MAWB",
              "awbNumber": "406-05444320",
              "mawbId": "16d80dca-0d4f-4bd0-8f24-9b2b1f5f6e1a",
              "reservedPieces": 12,
              "receivedPieces": 10,
              "assignedTotal": 3,
              "availablePieces": 7,
              "existingOnUld": 3,
              "commodityType": "DRY_CARGO",
              "destination": "MIA",
              "serverBuild": "ignored"
            }
        """.trimIndent()

        val lookup = json.decodeFromString<ScanLookup>(payload)

        assertEquals("MAWB", lookup.type)
        assertTrue(lookup.isMawb)
        assertEquals(7, lookup.piecesAvailable)
        assertEquals(3, lookup.piecesOnUld)
        assertEquals("406-05444320", lookup.assetLabel)
    }

    @Test
    fun scanPieceResultDecodesConfirmationAndErrors() {
        val ok = json.decodeFromString<ScanPieceResult>(
            """{"success":true,"message":"Pieza #4 registrada","pieceNumber":4,"totalOnUld":4,"availablePieces":8}""",
        )
        assertEquals(true, ok.success)
        assertEquals(4, ok.pieceNumber)
        assertEquals(4, ok.totalOnUld)

        val rejected = json.decodeFromString<ScanPieceResult>(
            """{"success":false,"error":"ULD not found"}""",
        )
        assertEquals("ULD not found", rejected.error)
        assertNull(rejected.pieceNumber)
    }

    @Test
    fun uldWeightsDecodeFromJsonNumbersAndStrings() {
        val numeric = json.decodeFromString<Uld>(
            """{"id":"u1","uldNumber":"PMC12345UPS","uldType":"PMC","grossWeightLbs":2500.50,"tareLbs":270,"status":"SEALED"}""",
        )
        assertEquals("2500.50", numeric.grossWeightLbs)
        assertEquals("270", numeric.tareLbs)
        assertEquals("Sello aplicado", numeric.statusLabel)
        assertEquals("PMC", numeric.effectiveUldType)

        val quoted = json.decodeFromString<Uld>(
            """{"uldNumber":"PMC12345UPS","grossWeightLbs":"1234.75","tareLbs":null}""",
        )
        assertEquals("1234.75", quoted.grossWeightLbs)
        assertNull(quoted.tareLbs)
    }

    @Test
    fun uldVolumePctNeedsBothSidesAndClamps() {
        // No weights at all -> unknown, never zero.
        assertNull(Uld.EMPTY.copy(grossWeightLbs = null).volumePct)

        // Known weight with a known type config -> value inside 0..100.
        val pct = Uld.EMPTY.copy(uldType = "PMC", grossWeightLbs = "100000").volumePct
        assertEquals(100, pct)
    }

    @Test
    fun receiptWeightsDecodeFromJsonNumbers() {
        val receipt = json.decodeFromString<WarehouseReceipt>(
            """{
                 "id":"r1","mawbNumber":"406-05444320","status":"DRAFT",
                 "mawbWeightGreatest":1200.5,
                 "actualWeightKg":544.31,
                 "chargeableWeightLbs":1201,
                 "roundUpKg":0.5,
                 "pieces":[{"pieceNumber":1,"lengthIn":48.0,"scaleWeightLbs":600.25}]
               }""".trimIndent(),
        )

        assertEquals("1200.5", receipt.mawbWeightGreatest)
        assertEquals("544.31", receipt.actualWeightKg)
        assertEquals("1201", receipt.chargeableWeightLbs)
        assertEquals("Borrador", receipt.stageLabel)
        assertEquals("600.25", receipt.pieces.single().scaleWeightLbs)
        assertEquals("48.0", receipt.pieces.single().lengthIn)
    }

    @Test
    fun mawbSummaryDecodesNumericAndStringWeightsAndDerivesLabels() {
        val numeric = json.decodeFromString<MawbSummary>(
            """{
                 "id":"m1","awbNumber":"406-05444320","origin":"SDQ","destination":"MIA",
                 "pieces":12,"reportedWeightKg":1024.5,"status":"RECEIVED","cashOnly":true,
                 "flightId":"f1"
               }""".trimIndent(),
        )

        assertEquals("1024.5", numeric.reportedWeightKg)
        assertEquals("SDQ → MIA", numeric.routeLabel)
        assertTrue(numeric.isReceived)
        assertEquals(true, numeric.cashOnly)

        val quoted = json.decodeFromString<MawbSummary>(
            """{"awbNumber":"406-00000001","reportedWeightKg":"0.00","status":"booked"}""",
        )
        assertEquals("0.00", quoted.reportedWeightKg)
        assertNull(quoted.routeLabel)
        assertEquals(false, quoted.isReceived)
    }

    @Test
    fun enumsResolveFromWireStringsWithoutThrowing() {
        assertEquals(UldStatus.SEALED, UldStatus.of("sealed"))
        assertEquals(UldStatus.OPEN, UldStatus.of("NOT_A_STATUS"))
        assertEquals(UldType.PMC, UldType.of("pmc"))
        assertNull(UldType.of("Zzz"))
        assertEquals(CommodityType.DRY_CARGO, CommodityType.fromString("dry_cargo"))
        assertNull(CommodityType.fromString(""))
    }
}
