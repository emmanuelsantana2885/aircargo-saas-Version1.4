package com.aircargo.mobile.shared.scanning

import com.aircargo.mobile.shared.offline.DeliveryResult
import com.aircargo.mobile.shared.offline.OfflineAction
import com.aircargo.mobile.shared.offline.OfflineActionStatus
import com.aircargo.mobile.shared.offline.OfflineActionType
import com.aircargo.mobile.shared.offline.SyncCommand
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ScanningOutboxSenderTest {
    @Test
    fun pieceDeliveryValidatesLookupAndUsesStableKeyAndMappedUldId() = runTest {
        val service = FakeScanningService()
        val sender = ScanningOutboxSender(service, accessToken = { "access-token" })
        val action = action(
            type = OfflineActionType.SCAN_PIECE,
            payload = Json.encodeToString(QueuedPieceScan(awbNumber = "406-05444320")).encodeToByteArray(),
            idempotencyKey = "stable-piece-key",
            localEntityId = "local-uld-1",
        )

        val result = sender.send(SyncCommand(action, resolvedServerUldId = "server-uld-1"))

        assertEquals(DeliveryResult.Confirmed("mawb-1"), result)
        assertEquals("406-05444320", service.lookupCode)
        assertEquals("server-uld-1", service.lookupUldId)
        assertEquals("server-uld-1", service.pieceCommand?.uldId)
        assertEquals("stable-piece-key", service.pieceIdempotencyKey)
    }

    @Test
    fun unknownLookupDoesNotSubmitPiece() = runTest {
        val service = FakeScanningService().apply {
            lookupResult = ScanApiResult(statusCode = 404, error = "Code not found")
        }
        val sender = ScanningOutboxSender(service, accessToken = { "access-token" })
        val action = action(
            type = OfflineActionType.SCAN_PIECE,
            payload = Json.encodeToString(QueuedPieceScan(uldId = "server-uld-1", awbNumber = "ABC12345"))
                .encodeToByteArray(),
        )

        val result = sender.send(SyncCommand(action, resolvedServerUldId = null))

        assertEquals(DeliveryResult.Rejected("Code not found"), result)
        assertNull(service.pieceCommand)
    }

    @Test
    fun uldCreateSendsItsOriginalIdempotencyKey() = runTest {
        val service = FakeScanningService()
        val sender = ScanningOutboxSender(service, accessToken = { "access-token" })
        val command = UldCreateCommand(
            flightId = "flight-1",
            uldNumber = "PMC12345",
            uldType = "PMC",
            sealNumber = "SC-AB1234",
        )
        val action = action(
            type = OfflineActionType.ULD_CREATE,
            payload = Json.encodeToString(command).encodeToByteArray(),
            idempotencyKey = "stable-uld-key",
            localEntityId = "local-uld-1",
        )

        val result = sender.send(SyncCommand(action, resolvedServerUldId = null))

        assertEquals(DeliveryResult.Confirmed("server-uld-1"), result)
        assertEquals("stable-uld-key", service.createIdempotencyKey)
        assertEquals("PMC12345", service.createdUld?.uldNumber)
    }

    @Test
    fun missingCredentialsLeaveQueuedActionsRetryable() = runTest {
        val service = FakeScanningService()
        val sender = ScanningOutboxSender(service, accessToken = { null })
        val action = action(
            type = OfflineActionType.SCAN_PIECE,
            payload = Json.encodeToString(QueuedPieceScan(uldId = "server-uld-1", awbNumber = "ABC12345"))
                .encodeToByteArray(),
        )

        assertIs<DeliveryResult.Retryable>(sender.send(SyncCommand(action, resolvedServerUldId = null)))
    }

    private fun action(
        type: OfflineActionType,
        payload: ByteArray,
        idempotencyKey: String = "idempotency-key",
        localEntityId: String? = null,
    ) = OfflineAction(
        actionId = "action-1",
        ownerUserId = "user-1",
        siteId = "site-1",
        actionType = type,
        localEntityId = localEntityId,
        payload = payload,
        idempotencyKey = idempotencyKey,
        createdAtEpochMillis = 1,
        retryExpiresAtEpochMillis = 100,
        status = OfflineActionStatus.PENDING,
        attemptCount = 0,
        lastError = null,
        dependencies = emptyList(),
    )

    private class FakeScanningService : ScanningService {
        var lookupCode: String? = null
        var lookupUldId: String? = null
        var lookupResult = ScanApiResult(200, ScanLookup(type = "MAWB", mawbId = "mawb-1"))
        var pieceCommand: ScanPieceCommand? = null
        var pieceIdempotencyKey: String? = null
        var createdUld: UldCreateCommand? = null
        var createIdempotencyKey: String? = null

        override suspend fun flights(accessToken: String) = ScanApiResult<List<FlightSummary>>(200, emptyList())

        override suspend fun createUld(
            accessToken: String,
            command: UldCreateCommand,
            idempotencyKey: String,
        ): ScanApiResult<UldRecord> {
            createdUld = command
            createIdempotencyKey = idempotencyKey
            return ScanApiResult(201, UldRecord(id = "server-uld-1", uldNumber = command.uldNumber))
        }

        override suspend fun updateSeal(accessToken: String, command: UldSealUpdateCommand) =
            ScanApiResult(200, UldRecord(id = command.uldId, sealNumber = command.sealNumber))

        override suspend fun lookup(accessToken: String, code: String, uldId: String?): ScanApiResult<ScanLookup> {
            lookupCode = code
            lookupUldId = uldId
            return lookupResult
        }

        override suspend fun scanPiece(
            accessToken: String,
            command: ScanPieceCommand,
            idempotencyKey: String,
        ): ScanApiResult<ScanPieceResponse> {
            pieceCommand = command
            pieceIdempotencyKey = idempotencyKey
            return ScanApiResult(200, ScanPieceResponse(success = true, mawbId = "mawb-1"))
        }

        override suspend fun undoLastPiece(accessToken: String, uldId: String, mawbId: String) =
            ScanApiResult(200, true)
    }
}