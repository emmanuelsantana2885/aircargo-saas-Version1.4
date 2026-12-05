package com.aircargo.mobile.shared.scanning

import com.aircargo.mobile.shared.offline.DeliveryResult
import com.aircargo.mobile.shared.offline.OfflineActionType
import com.aircargo.mobile.shared.offline.OfflineCommandSender
import com.aircargo.mobile.shared.offline.SyncCommand
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class ScanningOutboxSender(
    private val service: ScanningService,
    private val accessToken: () -> String?,
    private val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false },
) : OfflineCommandSender {
    override suspend fun send(command: SyncCommand): DeliveryResult {
        val token = accessToken()
            ?: return DeliveryResult.Retryable("Sign in again to sync this action")

        return when (command.action.actionType) {
            OfflineActionType.ULD_CREATE -> sendUldCreate(command, token)
            OfflineActionType.ULD_UPDATE -> sendUldUpdate(command, token)
            OfflineActionType.SCAN_PIECE -> sendPiece(command, token)
            OfflineActionType.RECEIPT_DRAFT_SAVE,
            OfflineActionType.RECEIPT_EMIT,
            -> DeliveryResult.Retryable("The receiving sync transport is not available yet")
        }
    }

    private suspend fun sendUldCreate(command: SyncCommand, token: String): DeliveryResult {
        val create = decode<UldCreateCommand>(command.action.payload)
            ?: return DeliveryResult.NeedsAttention("Queued ULD creation payload is invalid")
        val result = service.createUld(token, create, command.action.idempotencyKey)
        if (!result.isSuccessful) return failure(result.statusCode, result.error)
        val serverId = result.body?.id
            ?: return DeliveryResult.NeedsAttention("ULD create response did not contain a server id")
        return DeliveryResult.Confirmed(serverId)
    }

    private suspend fun sendUldUpdate(command: SyncCommand, token: String): DeliveryResult {
        val update = decode<UldSealUpdateCommand>(command.action.payload)
            ?: return DeliveryResult.NeedsAttention("Queued ULD update payload is invalid")
        val result = service.updateSeal(token, update)
        return if (result.isSuccessful) {
            DeliveryResult.Confirmed(update.uldId)
        } else {
            failure(result.statusCode, result.error)
        }
    }

    private suspend fun sendPiece(command: SyncCommand, token: String): DeliveryResult {
        val queued = decode<QueuedPieceScan>(command.action.payload)
            ?: return DeliveryResult.NeedsAttention("Queued piece scan payload is invalid")
        val uldId = command.resolvedServerUldId ?: queued.uldId
            ?: return DeliveryResult.NeedsAttention("Piece scan has no confirmed ULD id")
        val lookup = service.lookup(token, queued.awbNumber, uldId)
        if (!lookup.isSuccessful) return failure(lookup.statusCode, lookup.error)
        if (lookup.body?.type != "MAWB") {
            return DeliveryResult.Rejected("The scanned MAWB/HAWB code was not recognized")
        }
        val result = service.scanPiece(
            token,
            ScanPieceCommand(
                uldId = uldId,
                awbNumber = queued.awbNumber,
                source = queued.source,
                hawbNumber = queued.hawbNumber,
            ),
            command.action.idempotencyKey,
        )
        if (!result.isSuccessful) return failure(result.statusCode, result.error)
        val scanResult = result.body ?: return DeliveryResult.NeedsAttention("Scan response is missing")
        if (!scanResult.success) return DeliveryResult.Rejected(scanResult.error ?: scanResult.message ?: "Scan rejected")
        return DeliveryResult.Confirmed(scanResult.mawbId)
    }

    private fun failure(statusCode: Int, message: String?): DeliveryResult = when {
        statusCode == 401 || statusCode == 408 || statusCode == 409 || statusCode >= 500 ->
            DeliveryResult.Retryable(message ?: "Server is temporarily unavailable")

        else -> DeliveryResult.Rejected(message ?: "The server rejected the action")
    }

    private inline fun <reified T> decode(payload: ByteArray): T? =
        runCatching { json.decodeFromString<T>(payload.decodeToString()) }.getOrNull()
}

@kotlinx.serialization.Serializable
data class QueuedPieceScan(
    val uldId: String? = null,
    val awbNumber: String,
    val source: String = "BARCODE",
    val hawbNumber: String? = null,
)