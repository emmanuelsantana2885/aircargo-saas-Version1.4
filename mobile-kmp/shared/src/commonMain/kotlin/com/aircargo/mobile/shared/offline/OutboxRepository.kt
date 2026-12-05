package com.aircargo.mobile.shared.offline

import com.aircargo.mobile.shared.db.AirCargoDatabase
import kotlinx.coroutines.CancellationException
import kotlin.uuid.Uuid

class OutboxRepository(
    private val database: AirCargoDatabase,
    private val payloadCipher: PayloadCipher,
    private val nowEpochMillis: () -> Long,
) {
    private val queries get() = database.outboxQueries

    suspend fun enqueue(
        ownerUserId: String,
        siteId: String,
        actionType: OfflineActionType,
        plaintextPayload: ByteArray,
        localEntityId: String? = null,
        dependencies: List<String> = emptyList(),
    ): OutboxAction {
        require(ownerUserId.isNotBlank()) { "An authenticated user is required for offline work" }
        require(siteId.isNotBlank()) { "A selected site is required for offline work" }
        require(dependencies.distinct().size == dependencies.size) { "Duplicate action dependency" }
        if (actionType == OfflineActionType.ULD_CREATE) {
            require(!localEntityId.isNullOrBlank()) { "Offline ULD creation requires a local ULD id" }
        }

        dependencies.forEach { dependencyId ->
            val dependency = queries.selectActionById(dependencyId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Unknown outbox dependency: $dependencyId")
            require(dependency.ownerUserId == ownerUserId && dependency.siteId == siteId) {
                "Outbox dependencies must belong to the same user and site"
            }
        }

        val actionId = Uuid.random().toString()
        val idempotencyKey = Uuid.random().toString()
        val createdAt = nowEpochMillis()
        val retryExpiresAt = createdAt + RETRY_WINDOW_MILLIS
        val encryptedPayload = payloadCipher.encrypt(
            plaintext = plaintextPayload,
            associatedData = associatedData(actionId, ownerUserId, siteId),
        )
        database.transaction {
            queries.insertAction(
                action_id = actionId,
                owner_user_id = ownerUserId,
                site_id = siteId,
                action_type = actionType.name,
                local_entity_id = localEntityId,
                payload_ciphertext = encryptedPayload,
                idempotency_key = idempotencyKey,
                created_at_epoch_ms = createdAt,
                retry_expires_at_epoch_ms = retryExpiresAt,
                status = OfflineActionStatus.PENDING.name,
            )
            dependencies.forEach { dependencyId ->
                queries.insertDependency(actionId, dependencyId)
            }
        }
        return requireNotNull(getAction(actionId))
    }

    suspend fun getAction(actionId: String): OutboxAction? {
        val row = queries.selectActionById(actionId).executeAsOneOrNull() ?: return null
        return row.toOutboxAction()
    }

    suspend fun listForScope(ownerUserId: String, siteId: String): List<OutboxAction> =
        queries.selectActionsForScope(ownerUserId, siteId).executeAsList()
            .mapNotNull { getAction(it.actionId) }

    suspend fun nextReady(ownerUserId: String, siteId: String): OutboxAction? {
        val actions = listForScope(ownerUserId, siteId)
        val byId = actions.associateBy(OutboxAction::actionId)
        return actions.firstOrNull { action ->
            action.status == OfflineActionStatus.PENDING &&
                action.dependencies.all { byId[it]?.status == OfflineActionStatus.SYNCED }
        }
    }

    fun markInProgress(actionId: String) {
        queries.markInProgress(actionId)
    }

    fun cancelPendingAction(actionId: String): Boolean {
        val action = queries.selectActionById(actionId).executeAsOneOrNull() ?: return false
        if (action.status != OfflineActionStatus.PENDING.name) return false
        if (queries.selectDependentActions(actionId).executeAsList().isNotEmpty()) return false
        database.transaction { queries.deletePendingAction(actionId) }
        return queries.selectActionById(actionId).executeAsOneOrNull() == null
    }

    fun markPending(actionId: String, reason: String?) {
        queries.setActionStatus(OfflineActionStatus.PENDING.name, reason, actionId)
    }

    fun markRejected(actionId: String, reason: String) {
        queries.setActionStatus(OfflineActionStatus.REJECTED.name, reason, actionId)
    }

    fun markNeedsReconciliation(actionId: String, reason: String) {
        queries.setActionStatus(OfflineActionStatus.NEEDS_RECONCILIATION.name, reason, actionId)
    }

    suspend fun markSynced(action: OutboxAction, serverEntityId: String?) {
        if (action.actionType == OfflineActionType.ULD_CREATE) {
            val localUldId = action.localEntityId
            require(!localUldId.isNullOrBlank() && !serverEntityId.isNullOrBlank()) {
                "A confirmed ULD creation must include local and server ULD ids"
            }
            database.transaction {
                queries.upsertLocalUld(action.ownerUserId, action.siteId, localUldId, serverEntityId)
                queries.markActionSynced(action.actionId)
            }
        } else {
            queries.markActionSynced(action.actionId)
        }
    }

    fun resolveServerUldId(ownerUserId: String, siteId: String, localUldId: String): String? =
        queries.selectServerUldId(ownerUserId, siteId, localUldId).executeAsOneOrNull()

    fun recoverInterrupted(ownerUserId: String, siteId: String, now: Long) {
        queries.recoverInterruptedActions(now, now, ownerUserId, siteId)
        queries.expireActions(ownerUserId, siteId, now)
    }

    private suspend fun mapRow(row: com.aircargo.mobile.shared.db.SelectActionById): OutboxAction {
        val dependencies = queries.selectDependenciesForAction(row.actionId).executeAsList()
            .map { it }
        val status = OfflineActionStatus.valueOf(row.status)
        val payload = if (status == OfflineActionStatus.SYNCED) {
            ByteArray(0)
        } else {
            try {
                payloadCipher.decrypt(
                    ciphertext = row.payloadCiphertext,
                    associatedData = associatedData(row.actionId, row.ownerUserId, row.siteId),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                queries.setActionStatus(
                    OfflineActionStatus.NEEDS_RECONCILIATION.name,
                    "Encrypted outbox payload could not be verified",
                    row.actionId,
                )
                return OutboxAction(
                    actionId = row.actionId,
                    ownerUserId = row.ownerUserId,
                    siteId = row.siteId,
                    actionType = OfflineActionType.valueOf(row.actionType),
                    localEntityId = row.localEntityId,
                    payload = ByteArray(0),
                    idempotencyKey = row.idempotencyKey,
                    createdAtEpochMillis = row.createdAtEpochMs,
                    retryExpiresAtEpochMillis = row.retryExpiresAtEpochMs,
                    status = OfflineActionStatus.NEEDS_RECONCILIATION,
                    attemptCount = row.attemptCount.toInt(),
                    lastError = "Encrypted outbox payload could not be verified",
                    dependencies = dependencies,
                )
            }
        }
        return OutboxAction(
            actionId = row.actionId,
            ownerUserId = row.ownerUserId,
            siteId = row.siteId,
            actionType = OfflineActionType.valueOf(row.actionType),
            localEntityId = row.localEntityId,
            payload = payload,
            idempotencyKey = row.idempotencyKey,
            createdAtEpochMillis = row.createdAtEpochMs,
            retryExpiresAtEpochMillis = row.retryExpiresAtEpochMs,
            status = status,
            attemptCount = row.attemptCount.toInt(),
            lastError = row.lastError,
            dependencies = dependencies,
        )
    }

    private suspend fun com.aircargo.mobile.shared.db.SelectActionById.toOutboxAction(): OutboxAction =
        mapRow(this)

    private fun associatedData(actionId: String, ownerUserId: String, siteId: String): ByteArray =
        "$actionId\u0000$ownerUserId\u0000$siteId".encodeToByteArray()

    private companion object {
        const val RETRY_WINDOW_MILLIS = 6L * 24 * 60 * 60 * 1_000
    }
}