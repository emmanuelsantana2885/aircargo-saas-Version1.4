package com.aircargo.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.shared.auth.MobileSession
import com.aircargo.mobile.shared.offline.OutboxRepository
import com.aircargo.mobile.shared.offline.OutboxSyncCoordinator
import com.aircargo.mobile.shared.permissions.MobileArea
import com.aircargo.mobile.shared.permissions.PermissionPolicy
import com.aircargo.mobile.shared.warehouse.WarehouseService

private const val WORKSPACE_SYNC = "SYNC"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirCargoApp(
    session: MobileSession,
    service: WarehouseService,
    outboxRepository: OutboxRepository,
    outboxSyncCoordinator: OutboxSyncCoordinator,
    siteName: String,
    isOffline: Boolean,
    onSignOut: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    val policy = remember(session.permissions) { PermissionPolicy(session.permissions) }
    val areas = remember(policy) { policy.availableAreas() }
    var selectedArea by remember(areas) { mutableStateOf(areas.firstOrNull()) }
    var openWorkspace by remember { mutableStateOf<String?>(null) }

    when (openWorkspace) {
        WORKSPACE_SYNC -> {
            SyncStatusScreen(
                repository = outboxRepository,
                coordinator = outboxSyncCoordinator,
                ownerUserId = session.userId,
                siteId = session.selectedSiteId.orEmpty(),
                onExit = { openWorkspace = null },
            )
            return
        }

        MobileArea.ULD.name -> {
            UldFormScreen(
                service = service,
                session = session,
                isOffline = isOffline,
                onExit = { openWorkspace = null },
            )
            return
        }

        MobileArea.RECEIVING.name -> {
            ReceiptFormScreen(
                service = service,
                session = session,
                isOffline = isOffline,
                onExit = { openWorkspace = null },
            )
            return
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tabletLayout = maxWidth >= 600.dp
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.app_title))
                            Text(siteName, style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    actions = {
                        TextButton(onClick = { openWorkspace = WORKSPACE_SYNC }) {
                            Text(stringResource(R.string.sync_title))
                        }
                        TextButton(onClick = onSignOut) { Text(stringResource(R.string.action_sign_out)) }
                    },
                )
            },
            bottomBar = {
                if (!tabletLayout && areas.isNotEmpty()) {
                    NavigationBar {
                        areas.forEach { area ->
                            NavigationBarItem(
                                selected = area == selectedArea,
                                onClick = { selectedArea = area },
                                icon = { Icon(area.icon(), contentDescription = areaLabel(area)) },
                                label = { Text(areaLabel(area)) },
                            )
                        }
                    }
                }
            },
        ) { contentPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                if (tabletLayout && areas.isNotEmpty()) {
                    NavigationRail {
                        areas.forEach { area ->
                            NavigationRailItem(
                                selected = area == selectedArea,
                                onClick = { selectedArea = area },
                                icon = { Icon(area.icon(), contentDescription = areaLabel(area)) },
                                label = { Text(areaShortLabel(area)) },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (isOffline) {
                        Text(
                            text = stringResource(R.string.app_offline_banner),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (areas.isEmpty()) {
                        Text(
                            text = stringResource(R.string.app_no_workflows),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    } else {
                        selectedArea?.let { area ->
                            when (area) {
                                MobileArea.SCANNING -> AreaIntro(
                                    area = area,
                                    body = stringResource(R.string.app_scan_description),
                                    action = stringResource(R.string.app_scan_open),
                                    onAction = onOpenScanner,
                                )

                                MobileArea.ULD -> AreaIntro(
                                    area = area,
                                    body = stringResource(R.string.app_uld_description),
                                    action = stringResource(R.string.app_uld_open),
                                    onAction = { openWorkspace = area.name },
                                )

                                MobileArea.RECEIVING -> AreaIntro(
                                    area = area,
                                    body = stringResource(R.string.app_receipt_description),
                                    action = stringResource(R.string.app_receipt_open),
                                    onAction = { openWorkspace = area.name },
                                )

                                else -> WorkflowPlaceholder(area = area)
                            }
                        }
                        HandoffNotice(policy = policy)
                    }
                }
            }
        }
    }
}

@Composable
private fun AreaIntro(area: MobileArea, body: String, action: String, onAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = area.icon(),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(areaLabel(area), style = MaterialTheme.typography.headlineMedium)
        }
        Text(body, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onAction) {
            Icon(area.icon(), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(action)
        }
    }
}

@Composable
private fun WorkflowPlaceholder(area: MobileArea) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(areaLabel(area), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.app_workflow_pending),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun HandoffNotice(policy: PermissionPolicy) {
    val canScan = policy.canAccess(MobileArea.SCANNING)
    val canReceive = policy.canAccess(MobileArea.RECEIVING)
    val notice = when {
        canScan && !canReceive -> stringResource(R.string.app_handoff_scan)
        canReceive && !canScan -> stringResource(R.string.app_handoff_receipt)
        else -> null
    }
    if (notice != null) {
        Text(
            text = notice,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private fun MobileArea.icon(): ImageVector = when (this) {
    MobileArea.SCANNING -> Icons.Outlined.QrCodeScanner
    MobileArea.ULD -> Icons.Outlined.Inventory2
    MobileArea.RECEIVING -> Icons.Outlined.ReceiptLong
    MobileArea.FLIGHTS -> Icons.Outlined.Flight
    MobileArea.BOOKINGS -> Icons.Outlined.ShoppingCart
    MobileArea.AIR_WAYBILLS -> Icons.Outlined.Description
}

@Composable
private fun areaLabel(area: MobileArea): String = stringResource(
    when (area) {
        MobileArea.SCANNING -> R.string.area_scanning
        MobileArea.ULD -> R.string.area_uld
        MobileArea.RECEIVING -> R.string.area_receiving
        MobileArea.FLIGHTS -> R.string.area_flights
        MobileArea.BOOKINGS -> R.string.area_bookings
        MobileArea.AIR_WAYBILLS -> R.string.area_air_waybills
    },
)

@Composable
private fun areaShortLabel(area: MobileArea): String = stringResource(
    when (area) {
        MobileArea.SCANNING -> R.string.area_scanning_short
        MobileArea.ULD -> R.string.area_uld_short
        MobileArea.RECEIVING -> R.string.area_receiving_short
        MobileArea.FLIGHTS -> R.string.area_flights_short
        MobileArea.BOOKINGS -> R.string.area_bookings_short
        MobileArea.AIR_WAYBILLS -> R.string.area_air_waybills_short
    },
)
