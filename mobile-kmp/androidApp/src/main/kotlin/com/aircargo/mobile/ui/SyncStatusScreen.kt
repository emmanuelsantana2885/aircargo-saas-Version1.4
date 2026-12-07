package com.aircargo.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.shared.offline.OfflineActionStatus
import com.aircargo.mobile.shared.offline.OfflineActionType
import com.aircargo.mobile.shared.offline.OutboxAction
import com.aircargo.mobile.shared.offline.OutboxRepository
import com.aircargo.mobile.shared.offline.OutboxSyncCoordinator
import com.aircargo.mobile.shared.offline.SyncReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncStatusScreen(
    repository: OutboxRepository,
    coordinator: OutboxSyncCoordinator,
    ownerUserId: String,
    siteId: String,
    onExit: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val errorFallback = stringResource(R.string.sync_error)
    var actions by remember { mutableStateOf<List<OutboxAction>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var syncing by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<SyncReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        actions = repository.listForScope(ownerUserId, siteId)
        loading = false
    }

    LaunchedEffect(ownerUserId, siteId) { reload() }

    val pending = actions.count {
        it.status == OfflineActionStatus.PENDING || it.status == OfflineActionStatus.IN_PROGRESS
    }
    val needsReview = actions.count { it.status == OfflineActionStatus.NEEDS_RECONCILIATION }
    val rejected = actions.count { it.status == OfflineActionStatus.REJECTED }
    val synced = actions.count { it.status == OfflineActionStatus.SYNCED }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sync_title)) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (loading) {
                CircularProgressIndicator()
                return@Column
            }
            Text(stringResource(R.string.sync_pending, pending))
            Text(stringResource(R.string.sync_needs_reconciliation, needsReview))
            Text(stringResource(R.string.sync_rejected, rejected))
            Text(stringResource(R.string.sync_synced, synced))
            report?.let {
                Text(stringResource(R.string.sync_result, it.synced, it.rejected, it.needsReconciliation))
            }
            Button(
                onClick = {
                    syncing = true
                    error = null
                    scope.launch {
                        try {
                            report = coordinator.sync(ownerUserId, siteId)
                            reload()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = failure.message ?: errorFallback
                        } finally {
                            syncing = false
                        }
                    }
                },
                enabled = !syncing && pending > 0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (syncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(if (syncing) R.string.sync_syncing else R.string.sync_retry))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (actions.isEmpty()) {
                Text(stringResource(R.string.sync_empty))
            } else {
                actions.forEach { action ->
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(actionLabel(action.actionType), style = MaterialTheme.typography.titleSmall)
                            Text(
                                timeFormat.format(Date(action.createdAtEpochMillis)),
                                style = MaterialTheme.typography.labelSmall,
                            )
                            if (action.attemptCount > 0) {
                                Text(
                                    stringResource(R.string.sync_attempts, action.attemptCount),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            action.lastError?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        Text(
                            statusLabel(action.status),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor(action.status),
                        )
                    }
                }
            }
        }
    }
}

private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

@Composable
private fun actionLabel(type: OfflineActionType): String = stringResource(
    when (type) {
        OfflineActionType.ULD_CREATE -> R.string.sync_action_uld_create
        OfflineActionType.ULD_UPDATE -> R.string.sync_action_uld_update
        OfflineActionType.SCAN_PIECE -> R.string.sync_action_scan_piece
        OfflineActionType.RECEIPT_DRAFT_SAVE -> R.string.sync_action_receipt_draft
        OfflineActionType.RECEIPT_EMIT -> R.string.sync_action_receipt_emit
    },
)

@Composable
private fun statusLabel(status: OfflineActionStatus): String = stringResource(
    when (status) {
        OfflineActionStatus.PENDING -> R.string.sync_status_pending
        OfflineActionStatus.IN_PROGRESS -> R.string.sync_status_in_progress
        OfflineActionStatus.SYNCED -> R.string.sync_status_synced
        OfflineActionStatus.REJECTED -> R.string.sync_status_rejected
        OfflineActionStatus.NEEDS_RECONCILIATION -> R.string.sync_status_needs_reconciliation
    },
)

@Composable
private fun statusColor(status: OfflineActionStatus) = when (status) {
    OfflineActionStatus.PENDING -> MaterialTheme.colorScheme.tertiary
    OfflineActionStatus.IN_PROGRESS -> MaterialTheme.colorScheme.secondary
    OfflineActionStatus.SYNCED -> MaterialTheme.colorScheme.primary
    OfflineActionStatus.REJECTED,
    OfflineActionStatus.NEEDS_RECONCILIATION,
    -> MaterialTheme.colorScheme.error
}
