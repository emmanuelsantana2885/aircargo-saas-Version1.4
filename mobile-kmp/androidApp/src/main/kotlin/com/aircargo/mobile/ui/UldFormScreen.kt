package com.aircargo.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.shared.auth.MobileSession
import com.aircargo.mobile.shared.scanning.FlightSummary
import com.aircargo.mobile.shared.warehouse.Uld
import com.aircargo.mobile.shared.warehouse.UldCreatePayload
import com.aircargo.mobile.shared.warehouse.UldStatus
import com.aircargo.mobile.shared.warehouse.UldType
import com.aircargo.mobile.shared.warehouse.UldTypeConfig
import com.aircargo.mobile.shared.warehouse.UldTypeConfigCache
import com.aircargo.mobile.shared.warehouse.UldUpdatePayload
import com.aircargo.mobile.shared.warehouse.WarehouseService
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.uuid.Uuid

/**
 * Tablet-first ULD workspace: registry on the left, editable capture sheet on
 * the right. Weights are entered in pounds; kilograms are derived with the
 * standard 2.20462 factor and never sent as a second source of truth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UldFormScreen(
    service: WarehouseService,
    session: MobileSession,
    isOffline: Boolean,
    onExit: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var flights by remember { mutableStateOf<List<FlightSummary>>(emptyList()) }
    var selectedFlight by remember { mutableStateOf<FlightSummary?>(null) }
    var ulds by remember { mutableStateOf<List<Uld>>(emptyList()) }
    var typeConfigs by remember { mutableStateOf<List<UldTypeConfig>>(emptyList()) }
    var typeCodes by remember { mutableStateOf(UldType.entries.map { it.name }) }
    var search by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf(UldDraft()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onExit)

    suspend fun reloadUlds() {
        val token = session.accessToken
        val result = service.ulds(token, selectedFlight?.id)
        if (result.isSuccessful) ulds = result.body.orEmpty() else error = result.error
    }

    LaunchedEffect(session.userId) {
        loading = true
        val token = session.accessToken
        service.flights(token).body?.let { list ->
            flights = list
            if (selectedFlight == null) selectedFlight = list.firstOrNull()
        }
        service.uldTypeCatalog(token).body?.let { catalog ->
            val codes = catalog.map { it.codeUpper }.filter { it.isNotBlank() }
            if (codes.isNotEmpty()) typeCodes = codes
        }
        service.uldTypeConfigs(token, session.airlineId).body?.let { typeConfigs = it }
        reloadUlds()
        loading = false
    }

    LaunchedEffect(selectedFlight?.id) {
        if (!loading) reloadUlds()
    }

    fun startNew() {
        val code = typeCodes.firstOrNull() ?: UldType.PMC.name
        draft = UldDraft(
            uldType = code,
            tareLbs = formatLbs(defaultTareFor(code)),
        )
        message = null
        error = null
    }

    fun edit(uld: Uld) {
        draft = UldDraft.from(uld)
        message = null
        error = null
    }

    fun save() {
        if (saving) return
        if (draft.uldNumber.isBlank()) {
            error = "Enter the ULD number."
            return
        }
        val flight = selectedFlight
        if (draft.id == null && flight == null) {
            error = "Select a flight before creating a ULD."
            return
        }
        saving = true
        error = null
        scope.launch {
            try {
                val token = session.accessToken
                val result = if (draft.id == null) {
                    service.createUld(
                        token,
                        draft.toCreate(flightId = flight?.id.orEmpty(), airlineId = session.airlineId),
                        Uuid.random().toString(),
                    )
                } else {
                    service.updateUld(token, draft.id!!, draft.toUpdate())
                }
                if (result.isSuccessful) {
                    val saved = result.body
                    message = if (draft.id == null) "ULD ${saved?.uldNumber ?: draft.uldNumber} created." else "ULD updated."
                    draft = saved?.let { UldDraft.from(it) } ?: draft
                    reloadUlds()
                } else {
                    error = result.error ?: "Unable to save the ULD."
                }
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("ULD workspace")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) { Icon(Icons.Outlined.Close, contentDescription = "Close ULD workspace") }
                },
                actions = {
                    TextButton(onClick = onExit) { Text("Done") }
                },
            )
        },
    ) { contentPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            val wide = maxWidth >= 760.dp
            val listPane = @Composable {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FlightChip(
                        flights = flights,
                        selected = selectedFlight,
                        onSelect = { selectedFlight = it },
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Find ULD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::startNew, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New")
                        }
                        OutlinedButton(onClick = { scope.launch { loading = true; reloadUlds(); loading = false } }) {
                            Text("Refresh")
                        }
                    }
                    if (loading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ulds
                            .filter { uld ->
                                search.isBlank() ||
                                    uld.uldNumber.contains(search, ignoreCase = true) ||
                                    (uld.sealNumber?.contains(search, ignoreCase = true) == true)
                            }
                            .forEach { uld ->
                                UldRow(
                                    uld = uld,
                                    selected = draft.id == uld.id,
                                    onClick = { edit(uld) },
                                )
                            }
                        if (ulds.isEmpty() && !loading) {
                            Text(
                                "No ULDs on this flight yet. Create one to start the manifest.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            if (wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(320.dp)) { listPane() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UldSheet(
                            draft = draft,
                            onChange = { draft = it },
                            typeCodes = typeCodes,
                            typeConfigs = typeConfigs,
                            saving = saving,
                            message = message,
                            error = error,
                            isOffline = isOffline,
                            onSave = ::save,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.height(260.dp)) { listPane() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UldSheet(
                            draft = draft,
                            onChange = { draft = it },
                            typeCodes = typeCodes,
                            typeConfigs = typeConfigs,
                            saving = saving,
                            message = message,
                            error = error,
                            isOffline = isOffline,
                            onSave = ::save,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UldSheet(
    draft: UldDraft,
    onChange: (UldDraft) -> Unit,
    typeCodes: List<String>,
    typeConfigs: List<UldTypeConfig>,
    saving: Boolean,
    message: String?,
    error: String?,
    isOffline: Boolean,
    onSave: () -> Unit,
) {
    val heading = if (draft.id == null) "New ULD" else "ULD ${draft.uldNumber}"
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(heading, style = MaterialTheme.typography.headlineSmall)
        Text(draft.status, style = MaterialTheme.typography.labelLarge)
    }
    if (isOffline) {
        Text("Offline · ULD writes will be rejected until the connection returns.", color = MaterialTheme.colorScheme.error)
    }
    val config = typeConfigs.firstOrNull { it.uldType.equals(draft.uldType, ignoreCase = true) }
    val capacity = draft.capacityLbs ?: config?.maxGross ?: UldTypeConfigCache.getConfigFor(draft.uldType).maxGross
    val gross = draft.grossLbs.toDoubleOrNull()
    if (gross != null && capacity != null && capacity > 0) {
        val pct = (gross / capacity * 100.0)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LinearProgressIndicator(
                progress = { (pct / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Gross ${formatLbs(gross)} lb of ${formatLbs(capacity)} lb capacity (${pct.toInt().coerceIn(0, 100)}%)")
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = draft.uldNumber,
            onValueChange = { onChange(draft.copy(uldNumber = it.uppercase())) },
            label = { Text("ULD number") },
            singleLine = true,
            modifier = Modifier.weight(1.4f),
        )
        DropdownField(
            label = "Type",
            value = draft.uldType,
            options = typeCodes,
            onSelect = { code ->
                val tare = defaultTareFor(code, typeConfigs)
                onChange(
                    draft.copy(
                        uldType = code,
                        tareLbs = if (draft.tareLbs.isBlank()) formatLbs(tare) else draft.tareLbs,
                        capacityLbs = typeConfigs.firstOrNull { it.uldType.equals(code, true) }?.maxGross
                            ?: UldTypeConfigCache.getConfigFor(code).maxGross,
                    ),
                )
            },
            modifier = Modifier.weight(1f),
        )
        DropdownField(
            label = "Status",
            value = draft.status,
            options = UldStatus.entries.map { it.name },
            onSelect = { onChange(draft.copy(status = it)) },
            modifier = Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = draft.sealNumber,
            onValueChange = { onChange(draft.copy(sealNumber = it)) },
            label = { Text("Seal") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.position,
            onValueChange = { onChange(draft.copy(position = it)) },
            label = { Text("Position") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.config,
            onValueChange = { onChange(draft.copy(config = it)) },
            label = { Text("Config") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.destination,
            onValueChange = { onChange(draft.copy(destination = it.uppercase())) },
            label = { Text("Destination") },
            singleLine = true,
            modifier = Modifier.weight(0.8f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        WeightField("Tare lb", draft.tareLbs, Modifier.weight(1f)) { onChange(draft.copy(tareLbs = it)) }
        WeightField("Gross lb", draft.grossLbs, Modifier.weight(1f)) { onChange(draft.copy(grossLbs = it)) }
        OutlinedTextField(
            value = draft.netLbs?.let(::formatLbs) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Net lb") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.netKg?.let(::formatLbs) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Net kg") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = draft.loadedBy,
            onValueChange = { onChange(draft.copy(loadedBy = it)) },
            label = { Text("Loaded by") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.weighedBy,
            onValueChange = { onChange(draft.copy(weighedBy = it)) },
            label = { Text("Weighed by") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.confirmedWith,
            onValueChange = { onChange(draft.copy(confirmedWith = it)) },
            label = { Text("Confirmed with") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    OutlinedTextField(
        value = draft.notes,
        onValueChange = { onChange(draft.copy(notes = it)) },
        label = { Text("Notes") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onSave, enabled = !saving) {
            if (saving) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp))
            } else {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (draft.id == null) "Create ULD" else "Save changes")
            }
        }
        Text("Tare comes from the airline ULD type config; override it when the physical tag differs.")
    }
}

@Composable
private fun WeightField(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() || it == '.' }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun UldRow(uld: Uld, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(uld.uldNumber, fontWeight = FontWeight.SemiBold)
                Text(uld.effectiveUldType, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                buildString {
                    append(uld.statusLabel)
                    uld.grossWeightLbs?.let { append(" · ").append(formatLbs(it)).append(" lb") }
                    uld.volumePct?.let { append(" · ").append(it).append('%') }
                    if (selected) append(" · editing")
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun FlightChip(
    flights: List<FlightSummary>,
    selected: FlightSummary?,
    onSelect: (FlightSummary?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected?.displayName ?: "All flights")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("All flights") }, onClick = { expanded = false; onSelect(null) })
            flights.forEach { flight ->
                DropdownMenuItem(
                    text = { Text(flight.displayName) },
                    onClick = {
                        expanded = false
                        onSelect(flight)
                    },
                )
            }
        }
    }
}

@Composable
private fun DropdownField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

private fun defaultTareFor(code: String, configs: List<UldTypeConfig> = emptyList()): Double? =
    configs.firstOrNull { it.uldType.equals(code, ignoreCase = true) }?.defaultTare
        ?: UldTypeConfigCache.getConfigFor(code).defaultTare

private fun formatLbs(value: Double?): String {
    if (value == null) return ""
    val rounded = Math.round(value * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.005) rounded.toLong().toString() else rounded.toString()
}

private fun formatLbs(value: String): String = formatLbs(value.toDoubleOrNull())

/** Editable sheet model; keeps typed text so partial input is never clobbered. */
private data class UldDraft(
    val id: String? = null,
    val uldNumber: String = "",
    val uldType: String = UldType.PMC.name,
    val status: String = UldStatus.OPEN.name,
    val sealNumber: String = "",
    val position: String = "",
    val config: String = "",
    val destination: String = "",
    val tareLbs: String = "",
    val grossLbs: String = "",
    val loadedBy: String = "",
    val weighedBy: String = "",
    val confirmedWith: String = "",
    val notes: String = "",
    val capacityLbs: Double? = null,
) {
    val netLbs: Double?
        get() {
            val gross = grossLbs.toDoubleOrNull() ?: return null
            val tare = tareLbs.toDoubleOrNull() ?: 0.0
            return (gross - tare).takeIf { it > 0 }
        }

    val netKg: Double? get() = netLbs?.div(LB_PER_KG)

    fun toCreate(flightId: String, airlineId: String?) = UldCreatePayload(
        airlineId = airlineId,
        flightId = flightId,
        uldNumber = uldNumber.trim().uppercase(),
        uldType = uldType.uppercase(),
        sealNumber = sealNumber.trim(),
        status = status,
        position = position.ifBlank { null },
        config = config.ifBlank { null },
        tareLbs = tareLbs.ifBlank { null },
        grossWeightLbs = grossLbs.ifBlank { null },
        netWeightLbs = netLbs?.let(::formatLbs),
        tareKg = tareLbs.toDoubleOrNull()?.div(LB_PER_KG)?.let(::formatLbs),
        grossWeightKg = grossLbs.toDoubleOrNull()?.div(LB_PER_KG)?.let(::formatLbs),
        netWeightKg = netKg?.let(::formatLbs),
        notes = notes.ifBlank { null },
        destination = destination.ifBlank { null },
        loadedBy = loadedBy.ifBlank { null },
        weighedBy = weighedBy.ifBlank { null },
        confirmedWith = confirmedWith.ifBlank { null },
        skipOperatorValidation = true,
    )

    fun toUpdate() = UldUpdatePayload(
        sealNumber = sealNumber.trim().ifBlank { null },
        uldNumber = uldNumber.trim().uppercase(),
        uldType = uldType.uppercase(),
        status = status,
        position = position.ifBlank { null },
        config = config.ifBlank { null },
        tareLbs = tareLbs.ifBlank { null },
        grossWeightLbs = grossLbs.ifBlank { null },
        netWeightLbs = netLbs?.let(::formatLbs),
        tareKg = tareLbs.toDoubleOrNull()?.div(LB_PER_KG)?.let(::formatLbs),
        grossWeightKg = grossLbs.toDoubleOrNull()?.div(LB_PER_KG)?.let(::formatLbs),
        netWeightKg = netKg?.let(::formatLbs),
        notes = notes.ifBlank { null },
        destination = destination.ifBlank { null },
        loadedBy = loadedBy.ifBlank { null },
        weighedBy = weighedBy.ifBlank { null },
        confirmedWith = confirmedWith.ifBlank { null },
        skipOperatorValidation = true,
    )

    companion object {
        fun from(uld: Uld) = UldDraft(
            id = uld.id,
            uldNumber = uld.uldNumber,
            uldType = uld.effectiveUldType.ifBlank { UldType.PMC.name },
            status = uld.status ?: UldStatus.OPEN.name,
            sealNumber = uld.sealNumber.orEmpty(),
            position = uld.position.orEmpty(),
            config = uld.config.orEmpty(),
            destination = uld.destination.orEmpty(),
            tareLbs = uld.tareLbs.orEmpty(),
            grossLbs = uld.grossWeightLbs.orEmpty(),
            loadedBy = uld.loadedBy.orEmpty(),
            weighedBy = uld.weighedBy.orEmpty(),
            confirmedWith = uld.confirmedWith.orEmpty(),
            notes = uld.notes.orEmpty(),
            capacityLbs = uld.maxGrossLbs,
        )
    }
}

private const val LB_PER_KG = 2.20462
