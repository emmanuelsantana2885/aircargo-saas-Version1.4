package com.aircargo.mobile.shared.offline

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class OutboxSyncCoordinator(
    private val repository: OutboxRepository,
    private val sender: OfflineCommandSender,
    private val nowEpochMillis: () -> Long,
) {
    private val syncMutex = Mutex()

    suspend fun sync(ownerUserId: String, siteId: String): SyncReport = syncMutex.withLock {
        val now = nowEpochMillis()
        repository.recoverInterrupted(ownerUserId, siteId, now)
        var synced = 0
        var rejected = 0
        var needsReconciliation = repository.listForScope(ownerUserId, siteId)
            .count { it.status == OfflineActionStatus.NEEDS_RECONCILIATION }

        while (true) {
            val actions = repository.listForScope(ownerUserId, siteId)
            needsReconciliation += markActionsWithFailedDependencies(actions)
            val action = repository.nextReady(ownerUserId, siteId) ?: break
            if (nowEpochMillis() >= action.retryExpiresAtEpochMillis) {
                repository.markNeedsReconciliation(action.actionId, "Offline retry window expired")
                needsReconciliation++
                continue
            }

            val resolvedUldId = action.localEntityId?.let {
                repository.resolveServerUldId(ownerUserId, siteId, it)
            }
            if (action.localEntityId != null &&
                action.actionType != OfflineActionType.ULD_CREATE &&
                resolvedUldId == null
            ) {
                repository.markNeedsReconciliation(
                    action.actionId,
                    "Dependent ULD has no confirmed server id",
                )
                needsReconciliation++
                continue
            }

            repository.markInProgress(action.actionId)
            val delivery = try {
                sender.send(SyncCommand(action, resolvedUldId))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                repository.markPending(action.actionId, "Network unavailable; retry is queued")
                return@withLock SyncReport(synced, rejected, needsReconciliation, waitingForConnection = true)
            }

            when (delivery) {
                is DeliveryResult.Confirmed -> {
                    if (action.actionType == OfflineActionType.ULD_CREATE &&
                        delivery.serverEntityId.isNullOrBlank()
                    ) {
                        repository.markNeedsReconciliation(
                            action.actionId,
                            "ULD create response did not contain a server id",
                        )
                        needsReconciliation++
                    } else {
                        repository.markSynced(action, delivery.serverEntityId)
                        synced++
                    }
                }

                is DeliveryResult.Rejected -> {
                    repository.markRejected(action.actionId, delivery.reason)
                    rejected++
                }

                is DeliveryResult.NeedsAttention -> {
                    repository.markNeedsReconciliation(action.actionId, delivery.reason)
                    needsReconciliation++
                }

                is DeliveryResult.Retryable -> {
                    repository.markPending(action.actionId, delivery.reason)
                    return@withLock SyncReport(synced, rejected, needsReconciliation, waitingForConnection = true)
                }
            }
        }

        SyncReport(synced, rejected, needsReconciliation, waitingForConnection = false)
    }

    private fun markActionsWithFailedDependencies(actions: List<OutboxAction>): Int {
        val byId = actions.associateBy(OutboxAction::actionId)
        var marked = 0
        actions.filter { it.status == OfflineActionStatus.PENDING }.forEach { action ->
            val failedDependency = action.dependencies.firstOrNull { dependencyId ->
                byId[dependencyId]?.status in setOf(
                    OfflineActionStatus.REJECTED,
                    OfflineActionStatus.NEEDS_RECONCILIATION,
                )
            }
            if (failedDependency != null) {
                repository.markNeedsReconciliation(
                    action.actionId,
                    "Dependency $failedDependency needs attention",
                )
                marked++
            }
        }
        return marked
    }
}