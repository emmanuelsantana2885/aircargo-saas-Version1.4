package com.aircargo.mobile.shared.offline

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.aircargo.mobile.shared.db.AirCargoDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class OutboxSyncCoordinatorTest {
    @Test
    fun payloadIsEncryptedAndQueuedActionKeepsStableIdempotencyKey() = runTest {
        val (database, repository) = newRepository { NOW }
        val payload = "receipt draft payload".encodeToByteArray()
        val action = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.RECEIPT_DRAFT_SAVE,
            plaintextPayload = payload,
        )
        val rawRow = database.outboxQueries.selectActionById(action.actionId).executeAsOne()
        val restored = repository.getAction(action.actionId)

        assertNotEquals(payload.toList(), rawRow.payloadCiphertext.toList())
        assertEquals(payload.toList(), restored?.payload?.toList())
        assertEquals(action.idempotencyKey, restored?.idempotencyKey)
        assertEquals(OfflineActionStatus.PENDING, restored?.status)
    }

    @Test
    fun pieceScanWaitsForUldCreateAndUsesMappedServerId() = runTest {
        val (database, repository) = newRepository { NOW }
        val uldCreate = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.ULD_CREATE,
            localEntityId = LOCAL_ULD,
            plaintextPayload = "create ULD".encodeToByteArray(),
        )
        val pieceScan = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.SCAN_PIECE,
            localEntityId = LOCAL_ULD,
            dependencies = listOf(uldCreate.actionId),
            plaintextPayload = "scan piece".encodeToByteArray(),
        )
        val sent = mutableListOf<SyncCommand>()
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender { command ->
                sent += command
                if (command.action.actionType == OfflineActionType.ULD_CREATE) {
                    DeliveryResult.Confirmed(SERVER_ULD)
                } else {
                    DeliveryResult.Confirmed()
                }
            },
            nowEpochMillis = { NOW },
        )

        val report = coordinator.sync(OWNER, SITE)

        assertEquals(2, report.synced)
        assertEquals(listOf(uldCreate.actionId, pieceScan.actionId), sent.map { it.action.actionId })
        assertEquals(SERVER_ULD, sent.last().resolvedServerUldId)
        assertEquals(SERVER_ULD, repository.resolveServerUldId(OWNER, SITE, LOCAL_ULD))
        assertEquals(OfflineActionStatus.SYNCED, repository.getAction(pieceScan.actionId)?.status)
        assertTrue(database.outboxQueries.selectActionById(uldCreate.actionId).executeAsOne()
            .payloadCiphertext.isEmpty())
        assertTrue(database.outboxQueries.selectActionById(pieceScan.actionId).executeAsOne()
            .payloadCiphertext.isEmpty())
    }

    @Test
    fun rejectedUldCreateStopsDependentPieceScanForReconciliation() = runTest {
        val (_, repository) = newRepository { NOW }
        val uldCreate = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.ULD_CREATE,
            localEntityId = LOCAL_ULD,
            plaintextPayload = "create ULD".encodeToByteArray(),
        )
        val pieceScan = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.SCAN_PIECE,
            localEntityId = LOCAL_ULD,
            dependencies = listOf(uldCreate.actionId),
            plaintextPayload = "scan piece".encodeToByteArray(),
        )
        val sent = mutableListOf<String>()
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender { command ->
                sent += command.action.actionId
                DeliveryResult.Rejected("ULD validation failed")
            },
            nowEpochMillis = { NOW },
        )

        val report = coordinator.sync(OWNER, SITE)

        assertEquals(listOf(uldCreate.actionId), sent)
        assertEquals(1, report.rejected)
        assertEquals(1, report.needsReconciliation)
        assertEquals(OfflineActionStatus.NEEDS_RECONCILIATION, repository.getAction(pieceScan.actionId)?.status)
    }

    @Test
    fun retryableFailureReusesTheSameIdempotencyKey() = runTest {
        val (_, repository) = newRepository { NOW }
        val action = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.RECEIPT_DRAFT_SAVE,
            plaintextPayload = "draft".encodeToByteArray(),
        )
        val keys = mutableListOf<String>()
        var firstAttempt = true
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender { command ->
                keys += command.action.idempotencyKey
                if (firstAttempt) {
                    firstAttempt = false
                    DeliveryResult.Retryable("connection interrupted")
                } else {
                    DeliveryResult.Confirmed()
                }
            },
            nowEpochMillis = { NOW },
        )

        val first = coordinator.sync(OWNER, SITE)
        val queued = repository.getAction(action.actionId)
        val second = coordinator.sync(OWNER, SITE)

        assertTrue(first.waitingForConnection)
        assertEquals(OfflineActionStatus.PENDING, queued?.status)
        assertEquals(1, second.synced)
        assertEquals(listOf(action.idempotencyKey, action.idempotencyKey), keys)
    }

    @Test
    fun expiredActionStopsForReconciliationWithoutSending() = runTest {
        var now = NOW
        val (_, repository) = newRepository { now }
        val action = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.SCAN_PIECE,
            localEntityId = LOCAL_ULD,
            plaintextPayload = "scan".encodeToByteArray(),
        )
        var sendCount = 0
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender {
                sendCount++
                DeliveryResult.Confirmed()
            },
            nowEpochMillis = { now },
        )
        now = action.retryExpiresAtEpochMillis

        val report = coordinator.sync(OWNER, SITE)

        assertEquals(0, sendCount)
        assertEquals(1, report.needsReconciliation)
        assertEquals(OfflineActionStatus.NEEDS_RECONCILIATION, repository.getAction(action.actionId)?.status)
    }

    @Test
    fun interruptedActionIsRequeuedAndSyncedOnNextRun() = runTest {
        val (_, repository) = newRepository { NOW }
        val action = repository.enqueue(
            ownerUserId = OWNER,
            siteId = SITE,
            actionType = OfflineActionType.RECEIPT_DRAFT_SAVE,
            plaintextPayload = "draft".encodeToByteArray(),
        )
        repository.markInProgress(action.actionId)
        var sent = false
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender {
                sent = true
                DeliveryResult.Confirmed()
            },
            nowEpochMillis = { NOW },
        )

        val report = coordinator.sync(OWNER, SITE)

        assertTrue(sent)
        assertEquals(1, report.synced)
        assertEquals(OfflineActionStatus.SYNCED, repository.getAction(action.actionId)?.status)
    }

    @Test
    fun otherUserAndSiteActionsStayOutOfThisSyncScope() = runTest {
        val (_, repository) = newRepository { NOW }
        repository.enqueue(
            ownerUserId = "other-user",
            siteId = SITE,
            actionType = OfflineActionType.RECEIPT_DRAFT_SAVE,
            plaintextPayload = "other user".encodeToByteArray(),
        )
        repository.enqueue(
            ownerUserId = OWNER,
            siteId = "other-site",
            actionType = OfflineActionType.RECEIPT_DRAFT_SAVE,
            plaintextPayload = "other site".encodeToByteArray(),
        )
        var sendCount = 0
        val coordinator = OutboxSyncCoordinator(
            repository = repository,
            sender = OfflineCommandSender {
                sendCount++
                DeliveryResult.Confirmed()
            },
            nowEpochMillis = { NOW },
        )

        val report = coordinator.sync(OWNER, SITE)

        assertEquals(0, report.synced)
        assertFalse(report.waitingForConnection)
        assertEquals(0, sendCount)
    }

    @Test
    fun dependencyCannotCrossUserOrSiteScope() = runTest {
        val (_, repository) = newRepository { NOW }
        val otherScopeAction = repository.enqueue(
            ownerUserId = "other-user",
            siteId = SITE,
            actionType = OfflineActionType.ULD_CREATE,
            localEntityId = LOCAL_ULD,
            plaintextPayload = "create ULD".encodeToByteArray(),
        )
        var rejected = false
        try {
            repository.enqueue(
                ownerUserId = OWNER,
                siteId = SITE,
                actionType = OfflineActionType.SCAN_PIECE,
                localEntityId = LOCAL_ULD,
                dependencies = listOf(otherScopeAction.actionId),
                plaintextPayload = "scan piece".encodeToByteArray(),
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue(rejected)
    }

    private fun newRepository(now: () -> Long): Pair<AirCargoDatabase, OutboxRepository> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AirCargoDatabase.Schema.create(driver)
        val database = AirCargoDatabase(driver)
        return database to OutboxRepository(database, TestPayloadCipher(), now)
    }

    private class TestPayloadCipher : PayloadCipher {
        override suspend fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray =
            associatedData + plaintext

        override suspend fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray {
            require(ciphertext.size >= associatedData.size)
            require(ciphertext.copyOfRange(0, associatedData.size).contentEquals(associatedData))
            return ciphertext.copyOfRange(associatedData.size, ciphertext.size)
        }
    }

    private companion object {
        const val OWNER = "user-1"
        const val SITE = "site-1"
        const val LOCAL_ULD = "local-uld-1"
        const val SERVER_ULD = "server-uld-1"
        const val NOW = 1_700_000_000_000L
    }
}