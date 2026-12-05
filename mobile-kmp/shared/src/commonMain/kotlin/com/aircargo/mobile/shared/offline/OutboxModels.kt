package com.aircargo.mobile.shared.offline

enum class OfflineActionType {
    ULD_CREATE,
    ULD_UPDATE,
    SCAN_PIECE,
    RECEIPT_DRAFT_SAVE,
    RECEIPT_EMIT,
}

enum class OfflineActionStatus {
    PENDING,
    IN_PROGRESS,
    SYNCED,
    REJECTED,
    NEEDS_RECONCILIATION,
}

data class OutboxAction(
    val actionId: String,
    val ownerUserId: String,
    val siteId: String,
    val actionType: OfflineActionType,
    val localEntityId: String?,
    val payload: ByteArray,
    val idempotencyKey: String,
    val createdAtEpochMillis: Long,
    val retryExpiresAtEpochMillis: Long,
    val status: OfflineActionStatus,
    val attemptCount: Int,
    val lastError: String?,
    val dependencies: List<String>,
)

data class SyncCommand(
    val action: OutboxAction,
    val resolvedServerUldId: String?,
)

sealed interface DeliveryResult {
    data class Confirmed(val serverEntityId: String? = null) : DeliveryResult
    data class Rejected(val reason: String) : DeliveryResult
    data class Retryable(val reason: String) : DeliveryResult
    data class NeedsAttention(val reason: String) : DeliveryResult
}

fun interface OfflineCommandSender {
    suspend fun send(command: SyncCommand): DeliveryResult
}

data class SyncReport(
    val synced: Int,
    val rejected: Int,
    val needsReconciliation: Int,
    val waitingForConnection: Boolean,
)