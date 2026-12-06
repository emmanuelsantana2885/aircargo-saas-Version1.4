package com.aircargo.mobile.scanning

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.shared.auth.MobileSession
import com.aircargo.mobile.shared.scanning.ScanStep
import com.aircargo.mobile.shared.scanning.ScanWorkflowController
import com.aircargo.mobile.shared.scanning.ScanWorkflowState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanningScreen(
    controller: ScanWorkflowController,
    session: MobileSession,
    isOffline: Boolean,
    onExit: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var code by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }
    var flightMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(session.userId, session.selectedSiteId) {
        controller.initialize(session, isOffline)
    }
    BackHandler(onBack = onExit)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Guided ULD scan")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Outlined.Close, contentDescription = "Exit scanning")
                    }
                },
                actions = { TextButton(onClick = onExit) { Text("Done") } },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = state.step.icon(),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "Step ${state.step.ordinal + 1} of 3 · ${state.step.title()}",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            if (isOffline || state.isOffline) {
                Card {
                    Text(
                        "Offline · captured actions stay pending until the server confirms them.",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            FlightPicker(
                state = state,
                expanded = flightMenuExpanded,
                onExpandedChange = { flightMenuExpanded = it },
                onSelect = { flight -> scope.launch { controller.selectFlight(flight) } },
            )
            if (state.step == ScanStep.ULD && state.activeUld == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        enabled = !state.isBusy && state.selectedFlight != null,
                        onClick = { scope.launch { controller.startNewUld() } },
                    ) {
                        Icon(Icons.Outlined.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create new ULD")
                    }
                    Text(
                        "Existing ULDs are looked up before scanning; unknown codes are never auto-created.",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            state.activeUld?.let { active ->
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("ULD ${active.uldNumber}", style = MaterialTheme.typography.titleLarge)
                        Text("Type ${active.uldType} · Seal ${active.sealNumber ?: "not recorded"}")
                        Text(
                            if (active.serverUldId == null) "Pending server ULD creation"
                            else "Server ULD ${active.serverUldId}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            if (showCamera) {
                CameraBarcodePreview { scanned ->
                    scope.launch {
                        controller.processCode(scanned)
                        if (controller.state.value.error == null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }
                TextButton(onClick = { showCamera = false }) { Text("Close camera") }
            } else {
                OutlinedButton(onClick = { showCamera = true }, enabled = !state.isBusy) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan with camera")
                }
            }
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(state.step.inputLabel()) },
                singleLine = true,
                enabled = !state.isBusy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val submitted = code
                        code = ""
                        scope.launch { controller.processCode(submitted) }
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = !state.isBusy && code.isNotBlank(),
                onClick = {
                    val submitted = code
                    code = ""
                    scope.launch { controller.processCode(submitted) }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isBusy) CircularProgressIndicator()
                else Text("${state.step.actionLabel()} barcode")
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (state.history.isNotEmpty()) {
                Text("Scan history", style = MaterialTheme.typography.titleMedium)
                state.history.asReversed().forEach { entry ->
                    Card {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.scannedCode, style = MaterialTheme.typography.titleSmall)
                                Text(entry.message.orEmpty(), style = MaterialTheme.typography.bodySmall)
                            }
                            Text(entry.status)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        enabled = !state.isBusy,
                        onClick = { scope.launch { controller.undoLast() } },
                    ) {
                        Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Undo last piece")
                    }
                    TextButton(
                        enabled = !state.isBusy,
                        onClick = { scope.launch { controller.resetActiveUld() } },
                    ) {
                        Text("Finish ULD")
                    }
                }
            }
        }
    }
}

@Composable
private fun FlightPicker(
    state: ScanWorkflowState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (com.aircargo.mobile.shared.scanning.FlightSummary) -> Unit,
) {
    Box {
        OutlinedButton(
            onClick = { onExpandedChange(true) },
            enabled = state.flights.isNotEmpty() && !state.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(state.selectedFlight?.displayName ?: "Select an available flight")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            state.flights.forEach { flight ->
                DropdownMenuItem(
                    text = { Text(flight.displayName) },
                    onClick = {
                        onExpandedChange(false)
                        onSelect(flight)
                    },
                )
            }
        }
    }
}

private fun ScanStep.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    ScanStep.ULD -> Icons.Outlined.Inventory2
    ScanStep.SEAL -> Icons.Outlined.Lock
    ScanStep.PIECE -> Icons.Outlined.QrCodeScanner
}

private fun ScanStep.title(): String = when (this) {
    ScanStep.ULD -> "Scan ULD"
    ScanStep.SEAL -> "Scan seal"
    ScanStep.PIECE -> "Scan MAWB / HAWB"
}

private fun ScanStep.inputLabel(): String = when (this) {
    ScanStep.ULD -> "ULD barcode"
    ScanStep.SEAL -> "Seal barcode"
    ScanStep.PIECE -> "MAWB / HAWB barcode"
}

private fun ScanStep.actionLabel(): String = when (this) {
    ScanStep.ULD -> "Submit ULD"
    ScanStep.SEAL -> "Submit seal"
    ScanStep.PIECE -> "Submit piece"
}