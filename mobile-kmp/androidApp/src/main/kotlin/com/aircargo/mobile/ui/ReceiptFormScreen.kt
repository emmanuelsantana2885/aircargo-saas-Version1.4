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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.shared.auth.MobileSession
import com.aircargo.mobile.shared.warehouse.MawbSummary
import com.aircargo.mobile.shared.warehouse.ReceiptFormConfig
import com.aircargo.mobile.shared.warehouse.ReceiptPiecePayload
import com.aircargo.mobile.shared.warehouse.WarehouseReceipt
import com.aircargo.mobile.shared.warehouse.WarehouseReceiptPayload
import com.aircargo.mobile.shared.warehouse.WarehouseService
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.uuid.Uuid

/**
 * Tablet-first warehouse reception sheet.
 *
 * The MAWB drives everything: selecting one seeds the shipment parties, route,
 * declared pieces and the reservation flags; the operator then captures one row
 * per piece shape and the app derives the chargeable weight exactly like the web
 * app (dim lbs = volume / 194, dim kg = volume / 366, chargeable = the greater
 * of scaled and dimensional weight).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptFormScreen(
    service: WarehouseService,
    session: MobileSession,
    isOffline: Boolean,
    onExit: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mawbs by remember { mutableStateOf<List<MawbSummary>>(emptyList()) }
    var receipts by remember { mutableStateOf<List<WarehouseReceipt>>(emptyList()) }
    var formConfig by remember { mutableStateOf(ReceiptFormConfig()) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<MawbSummary?>(null) }
    var draft by remember { mutableStateOf(ReceiptDraft()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var emitting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onExit)

    suspend fun reload() {
        val token = session.accessToken
        val mawbResult = service.mawbs(token)
        if (mawbResult.isSuccessful) mawbs = mawbResult.body.orEmpty() else error = mawbResult.error
        service.receipts(token).body?.let { receipts = it }
        service.receiptFormConfig(token).body?.let { formConfig = it }
    }

    LaunchedEffect(session.userId) {
        loading = true
        reload()
        loading = false
    }

    fun selectMawb(mawb: MawbSummary) {
        selected = mawb
        val existing = receipts.firstOrNull {
            !it.superseded.orFalse() && (it.mawbId == mawb.id || it.mawbNumber == mawb.awbNumber)
        }
        draft = ReceiptDraft.from(mawb, existing)
        message = null
        error = null
    }

    fun emit() {
        val mawb = selected ?: return
        if (emitting) return
        if (draft.pieces.isEmpty()) {
            error = context.getString(R.string.receipt_error_no_pieces)
            return
        }
        if (draft.pieces.any { it.pieces.toIntOrNull() == null || it.pieces.toIntOrNull()!! <= 0 }) {
            error = context.getString(R.string.receipt_error_positive_pieces)
            return
        }
        if (isOffline) {
            error = context.getString(R.string.receipt_error_offline)
            return
        }
        emitting = true
        error = null
        message = null
        scope.launch {
            try {
                val payload = draft.toPayload(mawb, session.airlineId)
                val result = service.emitReceipt(session.accessToken, payload, Uuid.random().toString())
                if (result.isSuccessful) {
                    message = context.getString(
                        R.string.receipt_emitted_message,
                        result.body?.status ?: "EMITTED",
                        mawb.displayName,
                    )
                    reload()
                } else {
                    error = result.error ?: context.getString(R.string.receipt_error_emit)
                }
            } finally {
                emitting = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.receipt_title))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.receipt_close))
                    }
                },
                actions = { TextButton(onClick = onExit) { Text(stringResource(R.string.action_done)) } },
            )
        },
    ) { contentPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            val wide = maxWidth >= 820.dp
            val listPane = @Composable {
                PullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = {
                        scope.launch {
                            refreshing = true
                            try {
                                reload()
                            } finally {
                                refreshing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text(stringResource(R.string.receipt_find_mawb)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            mawbs
                                .filter { mawb ->
                                    search.isBlank() ||
                                        mawb.awbNumber.contains(search, ignoreCase = true) ||
                                        mawb.shipperName?.contains(search, ignoreCase = true) == true ||
                                        mawb.consigneeName?.contains(search, ignoreCase = true) == true
                                }
                                .forEach { mawb ->
                                    MawbRow(
                                        mawb = mawb,
                                        selected = selected?.id == mawb.id,
                                        received = mawb.isReceived || receipts.any {
                                            it.mawbId == mawb.id || it.mawbNumber == mawb.awbNumber
                                        },
                                        onClick = { selectMawb(mawb) },
                                    )
                                }
                            if (mawbs.isEmpty() && !loading) {
                                Text(stringResource(R.string.receipt_no_mawbs), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            val sheet = @Composable {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ReceiptSheet(
                        mawb = selected,
                        draft = draft,
                        onChange = { draft = it },
                        formConfig = formConfig,
                        existing = receipts.firstOrNull {
                            selected != null && !it.superseded.orFalse() &&
                                (it.mawbId == selected?.id || it.mawbNumber == selected?.awbNumber)
                        },
                        saving = emitting,
                        message = message,
                        error = error,
                        isOffline = isOffline,
                        onEmit = ::emit,
                    )
                }
            }

            if (wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(340.dp)) { listPane() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) { sheet() }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.height(240.dp)) { listPane() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) { sheet() }
                }
            }
        }
    }
}

@Composable
private fun ReceiptSheet(
    mawb: MawbSummary?,
    draft: ReceiptDraft,
    onChange: (ReceiptDraft) -> Unit,
    formConfig: ReceiptFormConfig,
    existing: WarehouseReceipt?,
    saving: Boolean,
    message: String?,
    error: String?,
    isOffline: Boolean,
    onEmit: () -> Unit,
) {
    if (mawb == null) {
        Card {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.receipt_select_mawb), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.receipt_select_mawb_hint))
            }
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(mawb.displayName, style = MaterialTheme.typography.headlineSmall)
            Text(
                listOfNotNull(
                    mawb.routeLabel,
                    mawb.pieces?.let { stringResource(R.string.receipt_declared_pcs, it) },
                    mawb.status,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(existing?.stageLabel ?: stringResource(R.string.receipt_pending_reception), style = MaterialTheme.typography.labelLarge)
    }
    existing?.let {
        Card {
            Text(
                stringResource(R.string.receipt_existing_warning, it.stageLabel.lowercase()),
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (isOffline) {
        Text(stringResource(R.string.receipt_offline), color = MaterialTheme.colorScheme.error)
    }

    SectionTitle(stringResource(R.string.receipt_shipment))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SheetField(stringResource(R.string.receipt_shipper), draft.shipperName, Modifier.weight(1f)) { onChange(draft.copy(shipperName = it)) }
        SheetField(stringResource(R.string.receipt_consignee), draft.consigneeName, Modifier.weight(1f)) { onChange(draft.copy(consigneeName = it)) }
        SheetField(stringResource(R.string.receipt_agent), draft.agentName, Modifier.weight(0.8f)) { onChange(draft.copy(agentName = it)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SheetField(stringResource(R.string.receipt_origin), draft.origin, Modifier.weight(0.6f), transform = { it.uppercase().take(3) }) {
            onChange(draft.copy(origin = it))
        }
        SheetField(stringResource(R.string.receipt_destination), draft.destination, Modifier.weight(0.6f), transform = { it.uppercase().take(3) }) {
            onChange(draft.copy(destination = it))
        }
        DecimalField(stringResource(R.string.receipt_reported_pcs), draft.reportedPieces, Modifier.weight(0.8f)) { onChange(draft.copy(reportedPieces = it)) }
        DecimalField(stringResource(R.string.receipt_greatest_lb), draft.greatestWeight, Modifier.weight(1f)) {
            onChange(draft.copy(greatestWeight = it))
        }
        DecimalField(stringResource(R.string.receipt_shipper_weight), draft.shipperWeight, Modifier.weight(1f)) {
            onChange(draft.copy(shipperWeight = it))
        }
    }

    SectionTitle(stringResource(R.string.receipt_checklist))
    val flags = listOf(
        "cashOnly" to stringResource(R.string.receipt_flag_cash_only),
        "bookedInAcoms" to stringResource(R.string.receipt_flag_booked_in_acoms),
        "docsProvided" to stringResource(R.string.receipt_flag_docs_provided),
        "customsCompleted" to stringResource(R.string.receipt_flag_customs_completed),
        "preBuilt" to stringResource(R.string.receipt_flag_pre_built),
        "looseTender" to stringResource(R.string.receipt_flag_loose_tender),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        flags.take(3).forEach { (key, label) ->
            FlagItem(label, draft.flags.contains(key)) { checked ->
                onChange(draft.copy(flags = draft.flags.toggle(key, checked)))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        flags.drop(3).forEach { (key, label) ->
            FlagItem(label, draft.flags.contains(key)) { checked ->
                onChange(draft.copy(flags = draft.flags.toggle(key, checked)))
            }
        }
    }

    if (formConfig.showsSealNumber || formConfig.showsDockBay || draft.sealNumber.isNotBlank()) {
        SectionTitle(stringResource(R.string.receipt_optional_functions))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (formConfig.showsSealNumber) {
                SheetField(stringResource(R.string.receipt_seal_number), draft.sealNumber, Modifier.weight(1f)) { onChange(draft.copy(sealNumber = it)) }
            }
            if (formConfig.showsDockBay) {
                SheetField(stringResource(R.string.receipt_dock_bay), draft.dockBay, Modifier.weight(1f)) { onChange(draft.copy(dockBay = it)) }
            }
        }
    }

    SectionTitle(stringResource(R.string.receipt_pieces))
    Text(
        stringResource(R.string.receipt_pieces_hint),
        style = MaterialTheme.typography.bodySmall,
    )
    draft.pieces.forEachIndexed { index, piece ->
        PieceRowEditor(
            index = index,
            piece = piece,
            onChange = { updated -> onChange(draft.copy(pieces = draft.pieces.replaceAt(index, updated))) },
            onRemove = { onChange(draft.copy(pieces = draft.pieces.filterIndexed { i, _ -> i != index })) },
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = {
                onChange(draft.copy(pieces = draft.pieces + PieceDraft(key = Uuid.random().toString())))
            },
        ) {
            Icon(Icons.Outlined.Inventory, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.receipt_add_piece))
        }
        TextButton(onClick = { onChange(draft.copy(pieces = emptyList())) }) { Text(stringResource(R.string.receipt_clear_rows)) }
    }

    Card {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.receipt_totals), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.receipt_totals_pieces, draft.totalPieces.toString()))
            Text(stringResource(R.string.receipt_totals_actual, fmt(draft.actualLbs), fmt(draft.actualKg)))
            Text(stringResource(R.string.receipt_totals_chargeable, fmt(draft.chargeableLbs), fmt(draft.chargeableKg)))
            if (draft.declaredPiecesMismatch) {
                Text(
                    stringResource(R.string.receipt_pieces_mismatch, draft.reportedPieces),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    SectionTitle(stringResource(R.string.receipt_handover))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SheetField(stringResource(R.string.receipt_delivered_by), draft.deliveredByName, Modifier.weight(1f)) {
            onChange(draft.copy(deliveredByName = it))
        }
        SheetField(stringResource(R.string.receipt_id_number), draft.deliveredByIdNum, Modifier.weight(0.7f)) {
            onChange(draft.copy(deliveredByIdNum = it))
        }
        SheetField(stringResource(R.string.receipt_received_by), draft.receivedByName, Modifier.weight(1f)) {
            onChange(draft.copy(receivedByName = it))
        }
        SheetField(stringResource(R.string.receipt_id_number), draft.receivedByIdNum, Modifier.weight(0.7f)) {
            onChange(draft.copy(receivedByIdNum = it))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SheetField(stringResource(R.string.receipt_broker), draft.brokerName, Modifier.weight(1f)) { onChange(draft.copy(brokerName = it)) }
        SheetField(stringResource(R.string.receipt_broker_id), draft.brokerIdNum, Modifier.weight(0.7f)) { onChange(draft.copy(brokerIdNum = it)) }
        SheetField(stringResource(R.string.receipt_dock_signature), draft.dockSignature, Modifier.weight(1f)) {
            onChange(draft.copy(dockSignature = it))
        }
    }
    SheetField(stringResource(R.string.receipt_observations), draft.observations, Modifier.fillMaxWidth(), minLines = 2) {
        onChange(draft.copy(observations = it))
    }
    SheetField(stringResource(R.string.receipt_remarks), draft.remarks, Modifier.fillMaxWidth(), minLines = 2) {
        onChange(draft.copy(remarks = it))
    }

    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(onClick = onEmit, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
        if (saving) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (existing == null) R.string.receipt_emit else R.string.receipt_emit_correction))
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PieceRowEditor(
    index: Int,
    piece: PieceDraft,
    onChange: (PieceDraft) -> Unit,
    onRemove: () -> Unit,
) {
    Card {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.receipt_row, index + 1), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.receipt_remove_row))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DecimalField(stringResource(R.string.receipt_piece_pieces), piece.pieces, Modifier.weight(0.8f)) { onChange(piece.copy(pieces = it)) }
                DecimalField(stringResource(R.string.receipt_piece_length), piece.length, Modifier.weight(1f)) { onChange(piece.copy(length = it)) }
                DecimalField(stringResource(R.string.receipt_piece_width), piece.width, Modifier.weight(1f)) { onChange(piece.copy(width = it)) }
                DecimalField(stringResource(R.string.receipt_piece_height), piece.height, Modifier.weight(1f)) { onChange(piece.copy(height = it)) }
                DecimalField(stringResource(R.string.receipt_piece_scale), piece.scaleLbs, Modifier.weight(1.1f)) {
                    onChange(piece.copy(scaleLbs = it))
                }
            }
            Text(
                stringResource(
                    R.string.receipt_piece_volume,
                    fmt(piece.volume),
                    fmt(piece.dimLbs),
                    fmt(piece.dimKg),
                    fmt(piece.scaleLbsTotal),
                    fmt(piece.chargeableLbs),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    HorizontalDivider()
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun FlagItem(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onCheckedChange(!checked) },
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SheetField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    transform: (String) -> String = { it },
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(transform(it)) },
        label = { Text(label) },
        singleLine = minLines == 1,
        minLines = minLines,
        modifier = modifier,
    )
}

@Composable
private fun DecimalField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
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
private fun MawbRow(mawb: MawbSummary, selected: Boolean, received: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(mawb.displayName, fontWeight = FontWeight.SemiBold)
                if (received) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.receipt_received), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text(
                listOfNotNull(
                    mawb.routeLabel,
                    mawb.pieces?.let { stringResource(R.string.receipt_mawb_pcs, it) },
                    mawb.shipperName,
                    if (selected) stringResource(R.string.receipt_selected) else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun Boolean?.orFalse(): Boolean = this == true

private fun Set<String>.toggle(key: String, checked: Boolean): Set<String> =
    if (checked) this + key else this - key

private fun <T> List<T>.replaceAt(index: Int, value: T): List<T> =
    mapIndexed { i, item -> if (i == index) value else item }

private fun fmt(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "—"
    val rounded = Math.round(value * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.005) rounded.toLong().toString() else rounded.toString()
}

/** Editable receipt state; text fields stay `String` so partial input survives. */
private data class ReceiptDraft(
    val shipperName: String = "",
    val consigneeName: String = "",
    val agentName: String = "",
    val origin: String = "",
    val destination: String = "",
    val reportedPieces: String = "",
    val greatestWeight: String = "",
    val shipperWeight: String = "",
    val flags: Set<String> = emptySet(),
    val sealNumber: String = "",
    val dockBay: String = "",
    val deliveredByName: String = "",
    val deliveredByIdNum: String = "",
    val receivedByName: String = "",
    val receivedByIdNum: String = "",
    val brokerName: String = "",
    val brokerIdNum: String = "",
    val dockSignature: String = "",
    val observations: String = "",
    val remarks: String = "",
    val pieces: List<PieceDraft> = listOf(PieceDraft(key = "initial")),
) {
    val totalPieces: Int get() = pieces.sumOf { it.pieces.toIntOrNull() ?: 0 }
    val actualLbs: Double get() = pieces.sumOf { it.scaleLbsTotal }
    val actualKg: Double get() = actualLbs / LB_PER_KG
    val chargeableLbs: Double get() = pieces.sumOf { it.chargeableLbs }
    val chargeableKg: Double get() = chargeableLbs / LB_PER_KG
    val declaredPiecesMismatch: Boolean
        get() {
            val declared = reportedPieces.toIntOrNull() ?: return false
            return totalPieces > 0 && declared != totalPieces
        }

    fun toPayload(mawb: MawbSummary, airlineId: String?): WarehouseReceiptPayload = WarehouseReceiptPayload(
        airlineId = mawb.airlineId ?: airlineId,
        mawbId = mawb.id,
        mawbNumber = mawb.awbNumber,
        shipperName = shipperName.ifBlank { mawb.shipperName },
        consigneeName = consigneeName.ifBlank { mawb.consigneeName },
        agentName = agentName.ifBlank { null },
        origin = origin.ifBlank { mawb.origin },
        destination = destination.ifBlank { mawb.destination },
        awbReportedPieces = reportedPieces.toIntOrNull() ?: mawb.pieces,
        mawbWeightGreatest = greatestWeight.ifBlank { null },
        shipperReportedWeight = shipperWeight.ifBlank { null },
        cashOnly = flags.contains("cashOnly"),
        bookedInAcoms = flags.contains("bookedInAcoms"),
        docsProvided = flags.contains("docsProvided"),
        customsCompleted = flags.contains("customsCompleted"),
        preBuilt = flags.contains("preBuilt"),
        looseTender = flags.contains("looseTender"),
        dimFactorDom = DIM_FACTOR_LBS.toInt(),
        dimFactorIntl = DIM_FACTOR_KG.toInt(),
        actualWeightLbs = fmtOrNull(actualLbs),
        actualWeightKg = fmtOrNull(actualKg),
        chargeableWeightLbs = fmtOrNull(chargeableLbs),
        chargeableWeightKg = fmtOrNull(chargeableKg),
        deliveredByName = deliveredByName.ifBlank { null },
        deliveredByIdNum = deliveredByIdNum.ifBlank { null },
        receivedByName = receivedByName.ifBlank { null },
        receivedByIdNum = receivedByIdNum.ifBlank { null },
        brokerName = brokerName.ifBlank { null },
        brokerIdNum = brokerIdNum.ifBlank { null },
        dockSignature = dockSignature.ifBlank { null },
        observations = observations.ifBlank { null },
        remarks = remarks.ifBlank { null },
        sealNumber = sealNumber.ifBlank { null },
        dockBay = dockBay.ifBlank { null },
        pieces = pieces.map { piece ->
            ReceiptPiecePayload(
                pieces = piece.pieces.toIntOrNull(),
                lengthIn = piece.length.ifBlank { null },
                widthIn = piece.width.ifBlank { null },
                heightIn = piece.height.ifBlank { null },
                scaleWeightLbs = piece.scaleLbs.ifBlank { null },
                scaleWeightKg = piece.scaleLbs.toDoubleOrNull()?.div(LB_PER_KG)?.let(::fmtOrNull),
                dimWeightLbs = fmtOrNull(piece.dimLbs),
                dimWeightKg = fmtOrNull(piece.dimKg),
                chargeableLbs = fmtOrNull(piece.chargeableLbs),
                chargeableKg = fmtOrNull(piece.chargeableLbs / LB_PER_KG),
            )
        },
    )

    companion object {
        fun from(mawb: MawbSummary, existing: WarehouseReceipt?): ReceiptDraft {
            if (existing == null) {
                return ReceiptDraft(
                    shipperName = mawb.shipperName.orEmpty(),
                    consigneeName = mawb.consigneeName.orEmpty(),
                    origin = mawb.origin.orEmpty(),
                    destination = mawb.destination.orEmpty(),
                    reportedPieces = mawb.pieces?.toString().orEmpty(),
                    flags = buildSet {
                        if (mawb.cashOnly == true) add("cashOnly")
                        if (mawb.bookedInAcoms == true) add("bookedInAcoms")
                        if (mawb.docsProvided == true) add("docsProvided")
                        if (mawb.customsCompleted == true) add("customsCompleted")
                        if (mawb.preBuilt == true) add("preBuilt")
                        if (mawb.looseTender == true) add("looseTender")
                    },
                )
            }
            return ReceiptDraft(
                shipperName = existing.shipperName.orEmpty(),
                consigneeName = existing.consigneeName.orEmpty(),
                agentName = existing.agentName.orEmpty(),
                origin = existing.origin.orEmpty(),
                destination = existing.destination.orEmpty(),
                reportedPieces = (existing.awbReportedPieces ?: mawb.pieces)?.toString().orEmpty(),
                greatestWeight = existing.mawbWeightGreatest.orEmpty(),
                shipperWeight = existing.shipperReportedWeight.orEmpty(),
                flags = buildSet {
                    if (existing.cashOnly == true) add("cashOnly")
                    if (existing.bookedInAcoms == true) add("bookedInAcoms")
                    if (existing.docsProvided == true) add("docsProvided")
                    if (existing.customsCompleted == true) add("customsCompleted")
                    if (existing.preBuilt == true) add("preBuilt")
                    if (existing.looseTender == true) add("looseTender")
                },
                sealNumber = existing.sealNumber.orEmpty(),
                dockBay = existing.dockBay.orEmpty(),
                deliveredByName = existing.deliveredByName.orEmpty(),
                deliveredByIdNum = existing.deliveredByIdNum.orEmpty(),
                receivedByName = existing.receivedByName.orEmpty(),
                receivedByIdNum = existing.receivedByIdNum.orEmpty(),
                brokerName = existing.brokerName.orEmpty(),
                brokerIdNum = existing.brokerIdNum.orEmpty(),
                dockSignature = existing.dockSignature.orEmpty(),
                observations = existing.observations.orEmpty(),
                remarks = existing.remarks.orEmpty(),
                pieces = existing.pieces.map { piece ->
                    PieceDraft(
                        key = piece.id ?: Uuid.random().toString(),
                        pieces = (piece.pieces ?: 1).toString(),
                        length = piece.lengthIn.orEmpty(),
                        width = piece.widthIn.orEmpty(),
                        height = piece.heightIn.orEmpty(),
                        scaleLbs = piece.scaleWeightLbs.orEmpty(),
                    )
                }.ifEmpty { listOf(PieceDraft(key = "initial")) },
            )
        }
    }
}

private data class PieceDraft(
    val key: String,
    val pieces: String = "1",
    val length: String = "",
    val width: String = "",
    val height: String = "",
    val scaleLbs: String = "",
) {
    val units: Int get() = pieces.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val volume: Double
        get() = (length.toDoubleOrNull() ?: 0.0) *
            (width.toDoubleOrNull() ?: 0.0) *
            (height.toDoubleOrNull() ?: 0.0)
    val dimLbs: Double get() = volume / DIM_FACTOR_LBS * units
    val dimKg: Double get() = volume / DIM_FACTOR_KG * units
    val scaleLbsTotal: Double get() = (scaleLbs.toDoubleOrNull() ?: 0.0) * units
    val chargeableLbs: Double get() = max(scaleLbsTotal, dimLbs)
}

private fun fmtOrNull(value: Double?): String? {
    if (value == null || value <= 0.0 || value.isNaN() || value.isInfinite()) return null
    val rounded = Math.round(value * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.005) rounded.toLong().toString() else rounded.toString()
}

private const val LB_PER_KG = 2.20462
private const val DIM_FACTOR_LBS = 194.0
private const val DIM_FACTOR_KG = 366.0
