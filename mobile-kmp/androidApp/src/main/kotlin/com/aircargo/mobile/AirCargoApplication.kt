package com.aircargo.mobile

import android.app.Application
import com.aircargo.mobile.shared.auth.AuthSessionManager
import com.aircargo.mobile.shared.auth.SecureSessionStore
import com.aircargo.mobile.shared.auth.AuthState
import com.aircargo.mobile.shared.network.GatewayAuthService
import com.aircargo.mobile.shared.scanning.GatewayScanningService
import com.aircargo.mobile.shared.network.createPlatformHttpClient
import com.aircargo.mobile.shared.security.AndroidSecureKeyValueStore
import com.aircargo.mobile.shared.offline.OutboxRepository
import com.aircargo.mobile.shared.offline.OutboxSyncCoordinator
import com.aircargo.mobile.shared.offline.createOutboxRepository
import com.aircargo.mobile.shared.scanning.ScanContextStore
import com.aircargo.mobile.shared.scanning.ScanWorkflowController
import com.aircargo.mobile.shared.scanning.ScanningOutboxSender
import com.aircargo.mobile.shared.warehouse.GatewayWarehouseService
import com.aircargo.mobile.shared.warehouse.WarehouseService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AirCargoApplication : Application() {
    private val secureStorageDelegate = lazy { AndroidSecureKeyValueStore(this) }
    private val httpClientDelegate = lazy { createPlatformHttpClient() }
    private val sessionManagerDelegate = lazy {
        val service = GatewayAuthService(httpClientDelegate.value, BuildConfig.API_BASE_URL)
        val store = SecureSessionStore(secureStorageDelegate.value)
        AuthSessionManager(
            service = service,
            store = store,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }
    val sessionManager: AuthSessionManager get() = sessionManagerDelegate.value
    val warehouseService: WarehouseService by lazy {
        GatewayWarehouseService(httpClientDelegate.value, BuildConfig.API_BASE_URL)
    }
    val outboxRepository: OutboxRepository by lazy {
        createOutboxRepository(this) { System.currentTimeMillis() }
    }
    private val currentAccessToken: () -> String? = {
        (sessionManager.state.value as? AuthState.Active)?.session?.accessToken
    }
    private val scanningService: GatewayScanningService by lazy {
        GatewayScanningService(httpClientDelegate.value, BuildConfig.API_BASE_URL)
    }
    val outboxSyncCoordinator: OutboxSyncCoordinator by lazy {
        OutboxSyncCoordinator(
            repository = outboxRepository,
            sender = ScanningOutboxSender(scanningService, currentAccessToken),
            nowEpochMillis = { System.currentTimeMillis() },
        )
    }
    val scanWorkflowController: ScanWorkflowController by lazy {
        ScanWorkflowController(
            service = scanningService,
            outboxRepository = outboxRepository,
            syncCoordinator = outboxSyncCoordinator,
            contextStore = ScanContextStore(secureStorageDelegate.value),
            accessToken = currentAccessToken,
            nowEpochMillis = { System.currentTimeMillis() },
        )
    }

    override fun onTerminate() {
        if (sessionManagerDelegate.isInitialized()) sessionManager.close()
        super.onTerminate()
    }
}