package com.aircargo.mobile.shared.scanning

import com.aircargo.mobile.shared.auth.MobileSession
import com.aircargo.mobile.shared.offline.OfflineActionStatus
import com.aircargo.mobile.shared.offline.OfflineActionType
import com.aircargo.mobile.shared.offline.OutboxRepository
import com.aircargo.mobile.shared.offline.OutboxSyncCoordinator
import com.aircargo.mobile.shared.permissions.MobileArea
import com.aircargo.mobile.shared.permissions.PermissionPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

data class ScanWorkflowState(
    val flights: List<FlightSummary> = emptyList(),
    val selectedFlight: FlightSummary? = null,
    val step: ScanStep = ScanStep.ULD,
    val activeUld: ActiveScanUld? = null,
    val isCreatingNewUld: Boolean = false,
    val isBusy: Boolean = false,
    val isOffline: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val history: List<ScanHistoryEntry> = emptyList(),
)

class ScanWorkflowController(
    private val service: ScanningService,
    private val outboxRepository: OutboxRepository,
    private val syncCoordinator: OutboxSyncCoordinator,
    private val contextStore: ScanContextStore,
    private val accessToken: () -> String?,
    private val nowEpochMillis: () -> Long,
    private val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false },
) {
    private val mutableState = MutableStateFlow(ScanWorkflowState())
    val state: StateFlow<ScanWorkflowState> = mutableState.asStateFlow()

    private var session: MobileSession? = null

    suspend fun initialize(session: MobileSession, isOffline: Boolean = false) {
        this.session = session
        val siteId = session.selectedSiteId
        if (siteId.isNullOrBlank()) {
            mutableState.value = ScanWorkflowState(error = "Select an operating site first")
            return
        }

        val cachedFlight = contextStore.readFlight(session.userId, siteId)
        var activeUld = contextStore.readActiveUld(session.userId, siteId)
        if (activeUld?.localUldId != null && activeUld.serverUldId == null) {
            val mappedId = outboxRepository.resolveServerUldId(
                session.userId,
                siteId,
                activeUld.localUldId,
            )
            if (mappedId != null) activeUld = activeUld.copy(serverUldId = mappedId)
        }
        val rawHistory = contextStore.readHistory(session.userId, siteId, nowEpochMillis())
        val filteredHistory = rawHistory.filter { entry ->
            activeUld == null || entry.serverUldId == activeUld.serverUldId ||
                entry.localUldId == activeUld.localUldId
        }
        mutableState.value = ScanWorkflowState(
            selectedFlight = cachedFlight,
            step = activeUld?.nextStep ?: ScanStep.ULD,
            activeUld = activeUld,
            isCreatingNewUld = activeUld?.localUldId != null && activeUld.serverUldId == null,
            isOffline = isOffline,
            history = filteredHistory,
            notice = if (isOffline) "Offline: captured actions will remain pending until confirmed." else null,
        )
        loadFlights()
    }

    suspend fun loadFlights() {
        val currentSession = session ?: return
        val token = accessToken()
        if (token == null) {
            mutableState.value = mutableState.value.copy(
                isOffline = true,
                notice = "Sign in again to refresh available flights.",
            )
            return
        }
        mutableState.value = mutableState.value.copy(isBusy = true, error = null)
        try {
            val result = service.flights(token)
            if (result.isSuccessful) {
                val flights = result.body.orEmpty()
                val cachedFlight = mutableState.value.selectedFlight
                val selected = cachedFlight?.takeIf { cached -> flights.any { it.id == cached.id } }
                if (cachedFlight != null && selected == null) {
                    contextStore.clearFlight(currentSession.userId, currentSession.selectedSiteId!!)
                }
                mutableState.value = mutableState.value.copy(
                    flights = flights,
                    selectedFlight = selected,
                    isBusy = false,
                    isOffline = false,
                    error = if (flights.isEmpty()) "No flights are available for this account." else null,
                    notice = null,
                )
            } else {
                mutableState.value = mutableState.value.copy(
                    isBusy = false,
                    isOffline = result.statusCode >= 500,
                    error = result.error ?: "Unable to load flights.",
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutableState.value = mutableState.value.copy(
                isBusy = false,
                isOffline = true,
                notice = if (mutableState.value.selectedFlight == null) {
                    "Connect to load an authorized flight before creating a new ULD."
                } else {
                    "Offline: using the last selected flight."
                },
            )
        }
    }

    // Shared-flight helpers -------------------------------------------------------------

    suspend fun selectFlight(flight: FlightSummary) {
        val currentSession = session ?: return
        val siteId = currentSession.selectedSiteId ?: return
        if (mutableState.value.flights.none { it.id == flight.id }) return
        contextStore.writeFlight(currentSession.userId, siteId, flight)
        mutableState.value = mutableState.value.copy(
            selectedFlight = flight,
            error = null,
            notice = null,
        )
    }

    suspend fun startNewUld() {
        if (session?.permissions?.let { PermissionPolicy(it).canAccess(MobileArea.SCANNING) } != true) {
            setError("Your account is not authorized to scan ULDs.")
            return
        }
        if (mutableState.value.selectedFlight == null) {
            setError("Select a flight before creating a new ULD.")
            return
        }
        mutableState.value = mutableState.value.copy(
            step = ScanStep.ULD,
            activeUld = null,
            isCreatingNewUld = true,
            error = null,
            notice = "Scan the new ULD number, then scan its seal before recording pieces.",
        )
        val currentSession = session ?: return
        val siteId = currentSession.selectedSiteId ?: return
        mutableState.value = mutableState.value.copy(history = emptyList())
        contextStore.clearActiveUld(currentSession.userId, siteId)
        contextStore.writeHistory(currentSession.userId, siteId, emptyList())
    }

    suspend fun processCode(rawCode: String) {
        val code = rawCode.trim()
        if (code.isEmpty() || mutableState.value.isBusy) return
        val currentSession = session ?: run {
            setError("Sign in to scan.")
            return
        }
        if (currentSession.selectedSiteId.isNullOrBlank()) {
            setError("Select an operating site first.")
            return
        }
        mutableState.value = mutableState.value.copy(isBusy = true, error = null)
        try {
            when (mutableState.value.step) {
                ScanStep.ULD -> processUldCode(code, currentSession)
                ScanStep.SEAL -> processSealCode(code, currentSession)
                ScanStep.PIECE -> processPieceCode(code, currentSession)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            setError(error.message ?: "Unable to process this barcode.")
        } finally {
            mutableState.value = mutableState.value.copy(isBusy = false)
        }
    }

    suspend fun undoLast() {
        val currentSession = session ?: return
        val activeUld = mutableState.value.activeUld ?: return
        val last = mutableState.value.history.lastOrNull() ?: return
        if (last.status == OfflineActionStatus.PENDING.name) {
            if (!outboxRepository.cancelPendingAction(last.actionId)) {
                setError("This queued scan has dependent work and cannot be undone yet.")
                return
            }
            updateHistory(last.actionId, null)
            mutableState.value = mutableState.value.copy(notice = "Pending scan removed from the device queue.")
            return
        }
        val token = accessToken()
        val serverUldId = activeUld.serverUldId
        val mawbId = last.mawbId
        if (last.status != OfflineActionStatus.SYNCED.name || token == null || serverUldId == null || mawbId == null) {
            setError("Undo is available only for a server-confirmed piece while online.")
            return
        }
        mutableState.value = mutableState.value.copy(isBusy = true, error = null)
        try {
            val result = service.undoLastPiece(token, serverUldId, mawbId)
            if (result.isSuccessful) {
                updateHistory(last.actionId, null)
                mutableState.value = mutableState.value.copy(notice = "Last confirmed piece was removed.")
            } else {
                setError(result.error ?: "Unable to undo the last piece.")
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            setError("Undo could not be confirmed. Refresh the ULD before trying again.")
        } finally {
            mutableState.value = mutableState.value.copy(isBusy = false)
        }
    }

    suspend fun resetActiveUld() {
        val currentSession = session ?: return
        val siteId = currentSession.selectedSiteId ?: return
        contextStore.clearActiveUld(currentSession.userId, siteId)
        mutableState.value = mutableState.value.copy(
            activeUld = null,
            step = ScanStep.ULD,
            isCreatingNewUld = false,
            history = emptyList(),
            error = null,
            notice = null,
        )
        contextStore.writeHistory(currentSession.userId, siteId, emptyList())
    }

    private suspend fun processUldCode(code: String, currentSession: MobileSession) {
        if (classifyScanCode(code) != ScanCodeType.ULD) {
            setError("Scan a valid ULD barcode first (for example PMC-12345).")
            return
        }
        val upper = code.trim().uppercase()
        if (mutableState.value.isCreatingNewUld) {
            val flight = mutableState.value.selectedFlight
                ?: return setError("Select a flight before creating a new ULD.")
            val localUld = ActiveScanUld(
                localUldId = "local-${Uuid.random()}",
                uldNumber = upper,
                uldType = upper.take(3),
                flightId = flight.id,
            )
            storeActiveUld(currentSession, localUld)
            mutableState.value = mutableState.value.copy(
                activeUld = localUld,
                step = ScanStep.SEAL,
                isCreatingNewUld = true,
                notice = "ULD number captured. Scan or enter its seal.",
            )
            return
        }

        val token = accessToken()
        if (token == null) {
            val cached = contextStore.readActiveUld(currentSession.userId, currentSession.selectedSiteId!!)
            if (cached?.serverUldId != null && cached.uldNumber.equals(upper, ignoreCase = true)) {
                mutableState.value = mutableState.value.copy(
                    activeUld = cached,
                    step = cached.nextStep,
                    isOffline = true,
                    notice = "Using the previously verified ULD while offline.",
                )
            } else {
                setError("This ULD cannot be verified offline. Reconnect or choose Create new ULD.")
            }
            return
        }

        val result = try {
            service.lookup(token, upper, null)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutableState.value = mutableState.value.copy(isOffline = true)
            val cached = contextStore.readActiveUld(currentSession.userId, currentSession.selectedSiteId!!)
            if (cached?.serverUldId != null && cached.uldNumber.equals(upper, ignoreCase = true)) {
                storeActiveUld(currentSession, cached)
                mutableState.value = mutableState.value.copy(
                    activeUld = cached,
                    step = cached.nextStep,
                    notice = "Using the previously verified ULD while offline.",
                )
            } else {
                setError("This ULD cannot be verified offline. Reconnect or choose Create new ULD.")
            }
            return
        }
        val found = result.body
        if (result.isSuccessful && found?.type == "ULD" && !found.uldId.isNullOrBlank()) {
            val uld = ActiveScanUld(
                serverUldId = found.uldId,
                uldNumber = found.uldNumber ?: upper,
                uldType = found.uldType ?: upper.take(3),
                flightId = found.flightId,
                sealNumber = null,
            )
            storeActiveUld(currentSession, uld)
            mutableState.value = mutableState.value.copy(
                activeUld = uld,
                step = ScanStep.SEAL,
                isCreatingNewUld = false,
                isOffline = false,
                notice = "Existing ULD verified. Scan or enter its seal.",
            )
        } else {
            setError(result.error ?: "ULD not found. Choose Create new ULD if you are authorized.")
        }
    }

    private suspend fun processSealCode(code: String, currentSession: MobileSession) {
        if (classifyScanCode(code) != ScanCodeType.SEAL) {
            setError("Enter a seal barcode (for example SC-ABC123).")
            return
        }
        val active = mutableState.value.activeUld
            ?: return setError("Scan and verify a ULD before scanning its seal.")
        val seal = code.trim().uppercase()
        val updated = active.copy(sealNumber = seal)
        val action = if (active.localUldId != null && active.serverUldId == null) {
            val flight = mutableState.value.selectedFlight
                ?: return setError("Select a flight before creating this ULD.")
            val payload = UldCreateCommand(
                airlineId = flight.airlineId,
                flightId = flight.id,
                uldNumber = active.uldNumber,
                uldType = active.uldType,
                sealNumber = seal,
            )
            outboxRepository.enqueue(
                ownerUserId = currentSession.userId,
                siteId = currentSession.selectedSiteId!!,
                actionType = OfflineActionType.ULD_CREATE,
                plaintextPayload = json.encodeToString(payload).encodeToByteArray(),
                localEntityId = active.localUldId,
            )
        } else {
            val uldId = active.serverUldId
                ?: return setError("This ULD has no server id. Reconnect before recording pieces.")
            val payload = UldSealUpdateCommand(uldId, seal)
            outboxRepository.enqueue(
                ownerUserId = currentSession.userId,
                siteId = currentSession.selectedSiteId!!,
                actionType = OfflineActionType.ULD_UPDATE,
                plaintextPayload = json.encodeToString(payload).encodeToByteArray(),
            )
        }
        val updatedUld = if (active.localUldId != null && active.serverUldId == null) {
            updated.copy(createActionId = action.actionId)
        } else {
            updated.copy(sealActionId = action.actionId)
        }
        storeActiveUld(currentSession, updatedUld)
        mutableState.value = mutableState.value.copy(
            activeUld = updatedUld,
            step = ScanStep.PIECE,
            isCreatingNewUld = false,
            notice = "Seal captured. You can scan MAWB/HAWB pieces; unconfirmed writes remain pending.",
        )
        syncAndRefreshUld(currentSession, updatedUld, action.actionId)
    }

    private suspend fun processPieceCode(code: String, currentSession: MobileSession) {
        if (classifyScanCode(code) != ScanCodeType.AIR_WAYBILL) {
            setError("Enter a valid MAWB or HAWB barcode.")
            return
        }
        val active = mutableState.value.activeUld
            ?: return setError("Scan a ULD and its seal before pieces.")
        if (active.serverUldId == null && active.createActionId == null) {
            return setError("This ULD has not been queued for creation yet.")
        }
        if (active.createActionId != null && active.serverUldId == null) {
            val createAction = outboxRepository.getAction(active.createActionId)
            if (createAction != null && createAction.status in setOf(
                    OfflineActionStatus.REJECTED,
                    OfflineActionStatus.NEEDS_RECONCILIATION,
                )
            ) {
                return setError(createAction.lastError ?: "Resolve the ULD creation before scanning pieces.")
            }
        }

        var mawbId: String? = null
        val token = accessToken()
        if (token != null) {
            try {
                val lookup = service.lookup(token, code, active.serverUldId)
                if (lookup.isSuccessful) {
                    val data = lookup.body
                    if (data?.type != "MAWB") {
                        setError("MAWB/HAWB code was not recognized.")
                        return
                    }
                    mawbId = data.mawbId
                } else if (lookup.statusCode in 400..499 && lookup.statusCode != 401) {
                    setError(lookup.error ?: "MAWB/HAWB code was not recognized.")
                    return
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(isOffline = true)
            }
        }

        val dependencies = listOfNotNull(active.createActionId, active.sealActionId).distinct()
        val queued = QueuedPieceScan(
            uldId = active.serverUldId,
            awbNumber = code.trim(),
            source = "BARCODE",
        )
        val action = outboxRepository.enqueue(
            ownerUserId = currentSession.userId,
            siteId = currentSession.selectedSiteId!!,
            actionType = OfflineActionType.SCAN_PIECE,
            plaintextPayload = json.encodeToString(queued).encodeToByteArray(),
            localEntityId = active.localUldId,
            dependencies = dependencies,
        )
        val entry = ScanHistoryEntry(
            actionId = action.actionId,
            scannedCode = code.trim(),
            status = OfflineActionStatus.PENDING.name,
            message = "Waiting for server confirmation",
            mawbId = mawbId,
            serverUldId = active.serverUldId,
            localUldId = active.localUldId,
            createdAtEpochMillis = nowEpochMillis(),
        )
        addHistory(currentSession, entry)
        mutableState.value = mutableState.value.copy(
            notice = "Piece captured. It remains pending until the server confirms it.",
            error = null,
        )
        syncAndRefreshPiece(currentSession, action.actionId)
    }

    private suspend fun syncAndRefreshUld(
        currentSession: MobileSession,
        activeUld: ActiveScanUld,
        actionId: String,
    ) {
        val report = syncCoordinator.sync(currentSession.userId, currentSession.selectedSiteId!!)
        val action = outboxRepository.getAction(actionId) ?: return
        val updatedUld = if (action.actionType == OfflineActionType.ULD_CREATE &&
            action.status == OfflineActionStatus.SYNCED
        ) {
            val serverId = outboxRepository.resolveServerUldId(
                currentSession.userId,
                currentSession.selectedSiteId,
                activeUld.localUldId!!,
            )
            activeUld.copy(serverUldId = serverId)
        } else {
            activeUld
        }
        storeActiveUld(currentSession, updatedUld)
        val notice = when (action.status) {
            OfflineActionStatus.SYNCED -> "ULD and seal confirmed by the server."
            OfflineActionStatus.REJECTED -> null
            OfflineActionStatus.NEEDS_RECONCILIATION -> null
            else -> "ULD/seal is pending sync and dependent piece scans will wait."
        }
        mutableState.value = mutableState.value.copy(
            activeUld = updatedUld,
            isOffline = report.waitingForConnection,
            notice = notice,
            error = action.lastError,
        )
    }

    private suspend fun syncAndRefreshPiece(currentSession: MobileSession, actionId: String) {
        val report = syncCoordinator.sync(currentSession.userId, currentSession.selectedSiteId!!)
        val action = outboxRepository.getAction(actionId) ?: return
        val message = when (action.status) {
            OfflineActionStatus.SYNCED -> "Server confirmed piece scan"
            OfflineActionStatus.REJECTED -> action.lastError ?: "Server rejected piece scan"
            OfflineActionStatus.NEEDS_RECONCILIATION -> action.lastError ?: "Piece needs reconciliation"
            else -> "Piece scan pending sync"
        }
        updateHistory(actionId) { entry ->
            entry.copy(status = action.status.name, message = message)
        }
        mutableState.value = mutableState.value.copy(
            isOffline = report.waitingForConnection,
            notice = message,
            error = if (action.status == OfflineActionStatus.REJECTED ||
                action.status == OfflineActionStatus.NEEDS_RECONCILIATION
            ) message else null,
        )
    }

    private suspend fun addHistory(currentSession: MobileSession, entry: ScanHistoryEntry) {
        val updated = (mutableState.value.history + entry).takeLast(50)
        mutableState.value = mutableState.value.copy(history = updated)
        contextStore.writeHistory(currentSession.userId, currentSession.selectedSiteId!!, updated)
    }

    private suspend fun updateHistory(actionId: String, transform: ((ScanHistoryEntry) -> ScanHistoryEntry)?) {
        val currentSession = session ?: return
        val siteId = currentSession.selectedSiteId ?: return
        val updated = if (transform == null) {
            mutableState.value.history.filterNot { it.actionId == actionId }
        } else {
            mutableState.value.history.map { entry ->
                if (entry.actionId == actionId) transform(entry) else entry
            }
        }
        mutableState.value = mutableState.value.copy(history = updated)
        contextStore.writeHistory(currentSession.userId, siteId, updated)
    }

    private suspend fun storeActiveUld(currentSession: MobileSession, activeUld: ActiveScanUld) {
        val siteId = currentSession.selectedSiteId ?: return
        contextStore.writeActiveUld(currentSession.userId, siteId, activeUld)
    }

    private fun setError(message: String) {
        mutableState.value = mutableState.value.copy(error = message, notice = null)
    }

}
