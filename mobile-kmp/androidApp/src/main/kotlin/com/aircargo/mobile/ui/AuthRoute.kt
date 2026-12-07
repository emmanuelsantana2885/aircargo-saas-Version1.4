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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.scanning.ScanningScreen
import com.aircargo.mobile.shared.auth.AuthSite
import com.aircargo.mobile.shared.auth.AuthSessionManager
import com.aircargo.mobile.shared.auth.AuthState
import com.aircargo.mobile.shared.auth.SignInResult
import com.aircargo.mobile.shared.offline.OfflineActionStatus
import com.aircargo.mobile.shared.offline.OutboxRepository
import com.aircargo.mobile.shared.offline.OutboxSyncCoordinator
import com.aircargo.mobile.shared.scanning.ScanWorkflowController
import com.aircargo.mobile.shared.warehouse.WarehouseService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AuthRoute(
    manager: AuthSessionManager,
    scanController: ScanWorkflowController,
    warehouseService: WarehouseService,
    outboxRepository: OutboxRepository,
    outboxSyncCoordinator: OutboxSyncCoordinator,
) {
    val state by manager.state.collectAsState()
    val scope = rememberCoroutineScope()
    var showingScanner by remember { mutableStateOf(false) }
    val activeScope = (state as? AuthState.Active)?.let {
        "${it.session.userId}:${it.session.selectedSiteId}"
    }
    LaunchedEffect(manager) { manager.restore() }
    LaunchedEffect(activeScope) { showingScanner = false }

    when (val current = state) {
        AuthState.Restoring -> CenteredMessage {
            CircularProgressIndicator()
            Text(stringResource(R.string.auth_restoring))
        }

        AuthState.SignedOut -> SignInScreen(manager)

        is AuthState.Active -> {
            val session = current.session
            var pendingCounts by remember(session.userId) { mutableStateOf<Map<String, Int>>(emptyMap()) }
            LaunchedEffect(session.userId, session.sites) {
                pendingCounts = session.sites.associate { site ->
                    site.id to outboxRepository.listForScope(session.userId, site.id).count {
                        it.status == OfflineActionStatus.PENDING ||
                            it.status == OfflineActionStatus.NEEDS_RECONCILIATION
                    }
                }
            }
            when {
                session.mustChangePassword -> MessageScreen(
                    title = stringResource(R.string.auth_password_update_title),
                    message = stringResource(R.string.auth_password_update_message),
                    onSignOut = { scope.launch { manager.logout() } },
                )

                session.sites.isEmpty() -> MessageScreen(
                    title = stringResource(R.string.auth_no_site_title),
                    message = stringResource(R.string.auth_no_site_message),
                    onSignOut = { scope.launch { manager.logout() } },
                )

                session.selectedSiteId == null -> SiteSelectionScreen(manager, session.sites, pendingCounts)

                showingScanner -> ScanningScreen(
                    controller = scanController,
                    session = session,
                    isOffline = current.isOffline,
                    onExit = { showingScanner = false },
                )

                else -> {
                    val siteName = session.sites.firstOrNull { it.id == session.selectedSiteId }?.name.orEmpty()
                    AirCargoApp(
                        session = session,
                        service = warehouseService,
                        outboxRepository = outboxRepository,
                        outboxSyncCoordinator = outboxSyncCoordinator,
                        siteName = siteName,
                        isOffline = current.isOffline,
                        onSignOut = { scope.launch { manager.logout() } },
                        onOpenScanner = { showingScanner = true },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignInScreen(manager: AuthSessionManager) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var totpCode by remember { mutableStateOf("") }
    var needsTotp by remember { mutableStateOf(false) }
    var enrollment by remember { mutableStateOf<MfaEnrollment?>(null) }
    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val errorMfaEnrollmentStart = stringResource(R.string.auth_error_mfa_enrollment_start)
    val errorEmailPasswordRequired = stringResource(R.string.auth_error_credentials_required)
    val errorTotpRequired = stringResource(R.string.auth_error_totp_required)
    val errorSignIn = stringResource(R.string.auth_error_sign_in)
    val errorCodeRequired = stringResource(R.string.auth_error_code_required)
    val mfaReadyMessage = stringResource(R.string.auth_mfa_ready)
    val errorMfaVerification = stringResource(R.string.auth_error_mfa_verification)
    val errorMfaEnrollment = stringResource(R.string.auth_error_mfa_enrollment)

    suspend fun beginEnrollment(enrollToken: String) {
        val response = manager.setupMfaEnrollment(enrollToken)
        val payload = response.payload
        val secret = payload?.secret
        if (response.isSuccessful && payload != null && secret != null) {
            enrollment = MfaEnrollment(
                token = enrollToken,
                secret = secret,
                otpAuthUrl = payload.otpAuthUrl,
            )
            needsTotp = false
            totpCode = ""
            errorMessage = null
        } else {
            errorMessage = payload?.error ?: payload?.message ?: errorMfaEnrollmentStart
        }
    }

    fun signIn(code: String? = null) {
        if (busy) return
        if (email.isBlank() || password.isBlank()) {
            errorMessage = errorEmailPasswordRequired
            return
        }
        busy = true
        errorMessage = null
        scope.launch {
            try {
                when (val result = manager.signIn(email.trim(), password, code)) {
                    SignInResult.SignedIn -> Unit
                    is SignInResult.MfaRequired -> {
                        needsTotp = true
                        errorMessage = result.message ?: errorTotpRequired
                    }

                    is SignInResult.EnrollmentRequired -> beginEnrollment(result.enrollToken)
                    is SignInResult.Rejected -> errorMessage = result.message
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: errorSignIn
            } finally {
                busy = false
            }
        }
    }

    fun submitEnrollment() {
        val setup = enrollment ?: return
        if (busy) return
        if (totpCode.isBlank()) {
            errorMessage = errorCodeRequired
            return
        }
        busy = true
        errorMessage = null
        scope.launch {
            try {
                val response = manager.enableMfaEnrollment(setup.token, setup.secret, totpCode.trim())
                if (response.isSuccessful && response.payload?.enrollSuccess == true) {
                    enrollment = null
                    needsTotp = true
                    totpCode = ""
                    errorMessage = mfaReadyMessage
                } else {
                    errorMessage = response.payload?.error ?: response.payload?.message ?: errorMfaVerification
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: errorMfaEnrollment
            } finally {
                busy = false
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.auth_sign_in_title)) }) }) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (enrollment == null) Icons.Outlined.Lock else Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (enrollment == null) stringResource(R.string.auth_sign_in_heading) else stringResource(R.string.auth_mfa_setup_heading),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Text(stringResource(R.string.auth_sign_in_subtitle))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.auth_email)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                enabled = enrollment == null && !busy,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.auth_password)) },
                visualTransformation = PasswordVisualTransformation(),
                enabled = enrollment == null && !busy,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            enrollment?.let { setup ->
                Text(stringResource(R.string.auth_mfa_setup_instruction))
                Text(setup.secret, style = MaterialTheme.typography.titleMedium)
                setup.otpAuthUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            if (needsTotp || enrollment != null) {
                OutlinedTextField(
                    value = totpCode,
                    onValueChange = { totpCode = it.filter(Char::isDigit).take(8) },
                    label = { Text(stringResource(R.string.auth_authenticator_code)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                enabled = !busy,
                onClick = {
                    if (enrollment != null) submitEnrollment() else signIn(totpCode.takeIf { needsTotp })
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (busy) {
                    CircularProgressIndicator()
                } else {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            enrollment != null -> stringResource(R.string.action_verify_finish)
                            needsTotp -> stringResource(R.string.action_verify_continue)
                            else -> stringResource(R.string.action_continue)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SiteSelectionScreen(
    manager: AuthSessionManager,
    sites: List<AuthSite>,
    pendingCounts: Map<String, Int>,
) {
    val scope = rememberCoroutineScope()
    val errorChooseSite = stringResource(R.string.auth_error_choose_site)
    var errorMessage by remember { mutableStateOf<String?>(null) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.auth_choose_site_title)) }) }) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.auth_choose_site_subtitle))
            sites.forEach { site ->
                Button(
                    onClick = {
                        scope.launch {
                            if (!manager.selectSite(site.id)) errorMessage = errorChooseSite
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Apartment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (site.code.isBlank()) site.name else stringResource(R.string.auth_site_label, site.name, site.code))
                    val pending = pendingCounts[site.id] ?: 0
                    if (pending > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.auth_pending_sync, pending),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = { scope.launch { manager.logout() } }) { Text(stringResource(R.string.action_sign_out)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageScreen(title: String, message: String, onSignOut: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(message, style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onSignOut) { Text(stringResource(R.string.action_sign_out)) }
        }
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

private data class MfaEnrollment(
    val token: String,
    val secret: String,
    val otpAuthUrl: String?,
)