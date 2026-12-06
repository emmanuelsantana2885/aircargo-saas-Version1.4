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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.scanning.ScanningScreen
import com.aircargo.mobile.shared.auth.AuthSite
import com.aircargo.mobile.shared.auth.AuthSessionManager
import com.aircargo.mobile.shared.auth.AuthState
import com.aircargo.mobile.shared.auth.SignInResult
import com.aircargo.mobile.shared.scanning.ScanWorkflowController
import com.aircargo.mobile.shared.warehouse.WarehouseService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AuthRoute(
    manager: AuthSessionManager,
    scanController: ScanWorkflowController,
    warehouseService: WarehouseService,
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
            Text("Restoring secure session")
        }

        AuthState.SignedOut -> SignInScreen(manager)

        is AuthState.Active -> {
            val session = current.session
            when {
                session.mustChangePassword -> MessageScreen(
                    title = "Password update required",
                    message = "Complete the required password change in the AirCargo web app, then sign in again.",
                    onSignOut = { scope.launch { manager.logout() } },
                )

                session.sites.isEmpty() -> MessageScreen(
                    title = "No site access",
                    message = "This account has no assigned active sites. Contact an administrator.",
                    onSignOut = { scope.launch { manager.logout() } },
                )

                session.selectedSiteId == null -> SiteSelectionScreen(manager, session.sites)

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
            errorMessage = payload?.error ?: payload?.message ?: "Unable to start MFA enrollment. Sign in again."
        }
    }

    fun signIn(code: String? = null) {
        if (busy) return
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Enter your email and password."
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
                        errorMessage = result.message ?: "Enter the current code from your authenticator app."
                    }

                    is SignInResult.EnrollmentRequired -> beginEnrollment(result.enrollToken)
                    is SignInResult.Rejected -> errorMessage = result.message
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: "Unable to complete sign in."
            } finally {
                busy = false
            }
        }
    }

    fun submitEnrollment() {
        val setup = enrollment ?: return
        if (busy) return
        if (totpCode.isBlank()) {
            errorMessage = "Enter a code from your authenticator app."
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
                    errorMessage = "MFA is set up. Enter a current code and sign in to continue."
                } else {
                    errorMessage = response.payload?.error ?: response.payload?.message ?: "MFA verification failed."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: "Unable to complete MFA enrollment."
            } finally {
                busy = false
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("AirCargo sign in") }) }) { contentPadding ->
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
                    if (enrollment == null) "Sign in to your site" else "Set up two-factor authentication",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Text("Use your AirCargo account. Mobile access follows backend permissions.")
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                enabled = enrollment == null && !busy,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                enabled = enrollment == null && !busy,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            enrollment?.let { setup ->
                Text("Add this account to an authenticator app using the setup key:")
                Text(setup.secret, style = MaterialTheme.typography.titleMedium)
                setup.otpAuthUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            if (needsTotp || enrollment != null) {
                OutlinedTextField(
                    value = totpCode,
                    onValueChange = { totpCode = it.filter(Char::isDigit).take(8) },
                    label = { Text("Authenticator code") },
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
                            enrollment != null -> "Verify and finish setup"
                            needsTotp -> "Verify and continue"
                            else -> "Continue"
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SiteSelectionScreen(manager: AuthSessionManager, sites: List<AuthSite>) {
    val scope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    Scaffold(topBar = { TopAppBar(title = { Text("Choose operating site") }) }) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Select the site for this session.")
            sites.forEach { site ->
                Button(
                    onClick = {
                        scope.launch {
                            if (!manager.selectSite(site.id)) errorMessage = "Choose an assigned site."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Apartment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (site.code.isBlank()) site.name else "${site.name} · ${site.code}")
                }
            }
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = { scope.launch { manager.logout() } }) { Text("Sign out") }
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
            TextButton(onClick = onSignOut) { Text("Sign out") }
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