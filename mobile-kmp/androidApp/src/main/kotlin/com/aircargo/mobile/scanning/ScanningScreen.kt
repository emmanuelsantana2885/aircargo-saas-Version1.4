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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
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
                        Text(stringResource(R.string.scanning_title))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.scanning_exit))
                    }
                },
                actions = { TextButton(onClick = onExit) { Text(stringResource(R.string.action_done)) } },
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
                    stringResource(R.string.scanning_step, state.step.ordinal + 1, stringResource(scanStepTitleRes(state.step))),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            if (isOffline || state.isOffline) {
                Card {
                    Text(
                        stringResource(R.string.scanning_offline),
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
                        Text(stringResource(R.string.scanning_create_uld))
                    }
                    Text(
                        stringResource(R.string.scanning_lookup_hint),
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
                        Text(stringResource(R.string.scanning_active_uld, active.uldNumber), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(
                                R.string.scanning_active_type_seal,
                                active.uldType,
                                active.sealNumber ?: stringResource(R.string.scanning_seal_not_recorded),
                            ),
                        )
                        val serverUldId = active.serverUldId
                        Text(
                            if (serverUldId == null) stringResource(R.string.scanning_pending_creation)
                            else stringResource(R.string.scanning_server_uld, serverUldId),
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
                TextButton(onClick = { showCamera = false }) { Text(stringResource(R.string.scanning_close_camera)) }
            } else {
                OutlinedButton(onClick = { showCamera = true }, enabled = !state.isBusy) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scanning_scan_camera))
                }
            }
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(stringResource(scanStepInputRes(state.step))) },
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
                else Text(stringResource(R.string.scanning_action_barcode, stringResource(scanStepInputRes(state.step))))
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (state.history.isNotEmpty()) {
                Text(stringResource(R.string.scanning_history), style = MaterialTheme.typography.titleMedium)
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
                        Text(stringResource(R.string.scanning_undo))
                    }
                    TextButton(
                        enabled = !state.isBusy,
                        onClick = { scope.launch { controller.resetActiveUld() } },
                    ) {
                        Text(stringResource(R.string.scanning_finish))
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
            Text(state.selectedFlight?.displayName ?: stringResource(R.string.scanning_select_flight))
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

private fun scanStepTitleRes(step: ScanStep): Int = when (step) {
    ScanStep.ULD -> R.string.scanning_step_title_uld
    ScanStep.SEAL -> R.string.scanning_step_title_seal
    ScanStep.PIECE -> R.string.scanning_step_title_piece
}

private fun scanStepInputRes(step: ScanStep): Int = when (step) {
    ScanStep.ULD -> R.string.scanning_input_uld
    ScanStep.SEAL -> R.string.scanning_input_seal
    ScanStep.PIECE -> R.string.scanning_input_piece
}