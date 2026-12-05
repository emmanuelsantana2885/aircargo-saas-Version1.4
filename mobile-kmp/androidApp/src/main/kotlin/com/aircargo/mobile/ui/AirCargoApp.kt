package com.aircargo.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.shared.permissions.MobileArea
import com.aircargo.mobile.shared.permissions.PermissionPolicy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirCargoApp(
    permissionCodes: Set<String>,
    siteName: String,
    isOffline: Boolean,
    onSignOut: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    val policy = remember(permissionCodes) { PermissionPolicy(permissionCodes) }
    val areas = remember(policy) { policy.availableAreas() }
    var selectedArea by remember(areas) { mutableStateOf(areas.firstOrNull()) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tabletLayout = maxWidth >= 600.dp
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("AirCargo operations")
                            Text(siteName, style = MaterialTheme.typography.labelMedium)
                        }
                    },
                    actions = {
                        TextButton(onClick = onSignOut) { Text("Sign out") }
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
                                icon = { Text(area.shortLabel()) },
                                label = { Text(area.label()) },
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
                                icon = { Text(area.shortLabel()) },
                                label = { Text(area.label()) },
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
                            text = "Offline · cached information only; writes remain pending until the server confirms them.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (areas.isEmpty()) {
                        Text(
                            text = "No mobile workflows are enabled for this account.",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    } else {
                        selectedArea?.let { area ->
                            if (area == MobileArea.SCANNING) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(area.label(), style = MaterialTheme.typography.headlineMedium)
                                    Text(
                                        "Follow the ULD → seal → MAWB/HAWB sequence. Offline writes stay pending until confirmed.",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Button(onClick = onOpenScanner) { Text("Open scanner") }
                                }
                            } else {
                                WorkflowPlaceholder(area = area)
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
private fun WorkflowPlaceholder(area: MobileArea) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(area.label(), style = MaterialTheme.typography.headlineMedium)
        Text(
            "This authorized workflow will be connected in its planned delivery stage.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun HandoffNotice(policy: PermissionPolicy) {
    val canScan = policy.canAccess(MobileArea.SCANNING)
    val canReceive = policy.canAccess(MobileArea.RECEIVING)
    val notice = when {
        canScan && !canReceive -> "After scanning, hand the shipment to a warehouse-authorized user for receipt capture."
        canReceive && !canScan -> "Scanning is performed by an operations/traffic-authorized user; continue with receipt capture."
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

private fun MobileArea.label(): String = when (this) {
    MobileArea.SCANNING -> "Scanning"
    MobileArea.RECEIVING -> "Receipts"
    MobileArea.FLIGHTS -> "Flights"
    MobileArea.BOOKINGS -> "Bookings"
    MobileArea.AIR_WAYBILLS -> "MAWB / HAWB"
}

private fun MobileArea.shortLabel(): String = when (this) {
    MobileArea.SCANNING -> "Scan"
    MobileArea.RECEIVING -> "Receipt"
    MobileArea.FLIGHTS -> "Flight"
    MobileArea.BOOKINGS -> "Book"
    MobileArea.AIR_WAYBILLS -> "AWB"
}