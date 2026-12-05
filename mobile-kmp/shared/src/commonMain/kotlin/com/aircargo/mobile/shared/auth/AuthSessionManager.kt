package com.aircargo.mobile.shared.auth

import com.aircargo.mobile.shared.network.AuthService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthState {
    data object Restoring : AuthState
    data object SignedOut : AuthState
    data class Active(
        val session: MobileSession,
        val isOffline: Boolean = false,
    ) : AuthState
}

class AuthSessionManager(
    private val service: AuthService,
    private val store: SecureSessionStore,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow<AuthState>(AuthState.Restoring)
    val state: StateFlow<AuthState> = mutableState.asStateFlow()

    private var foreground = false
    private var heartbeatJob: Job? = null

    suspend fun restore() {
        val saved = try {
            store.read()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (saved == null) {
            mutableState.value = AuthState.SignedOut
            return
        }

        val response = try {
            service.currentUser(saved.accessToken)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            publishActive(saved, isOffline = true)
            return
        }

        when {
            response.isSuccessful && response.payload != null -> applyProfile(saved, response.payload)
            response.statusCode == 401 -> refreshAndRestore(saved)
            else -> publishActive(saved, isOffline = response.statusCode >= 500)
        }
    }

    suspend fun signIn(email: String, password: String, totpCode: String? = null): SignInResult {
        val response = try {
            service.login(email, password, totpCode)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return SignInResult.Rejected("Unable to reach AirCargo. Check your connection and try again.")
        }
        val payload = response.payload

        if (response.statusCode == 428 && payload?.mfaRequired == true) {
            return SignInResult.MfaRequired(payload.message)
        }
        if (payload != null &&
            (payload.mfaEnrollmentRequired || (response.isSuccessful && payload.mfaReenrollmentNeeded))
        ) {
            val enrollToken = payload.enrollToken
                ?: return SignInResult.Rejected("The server did not provide an MFA enrollment token.")
            return SignInResult.EnrollmentRequired(enrollToken, payload.mfaReason)
        }
        if (!response.isSuccessful || payload == null) {
            return SignInResult.Rejected(payload?.error ?: payload?.message ?: "Unable to sign in.")
        }

        val accessToken = payload.token
        val refreshToken = payload.refreshToken
        val userId = payload.userId
        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank() || userId.isNullOrBlank()) {
            return SignInResult.Rejected("The server response did not contain a complete session.")
        }

        val sites = activeSites(payload.sites)
        val session = MobileSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = payload.email.orEmpty(),
            fullName = payload.fullName.orEmpty(),
            role = payload.role.orEmpty(),
            airlineId = payload.airlineId,
            hasPasswordSet = payload.hasPasswordSet,
            mustChangePassword = payload.mustChangePassword,
            mfaEnabled = payload.mfaEnabled,
            permissions = payload.permissions,
            sites = sites,
            selectedSiteId = sites.singleOrNull()?.id,
        )
        return try {
            store.write(session)
            publishActive(session)
            SignInResult.SignedIn
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SignInResult.Rejected("Could not securely save the session on this device.")
        }
    }

    suspend fun setupMfaEnrollment(enrollToken: String): AuthApiResult =
        service.setupMfaEnrollment(enrollToken)

    suspend fun enableMfaEnrollment(
        enrollToken: String,
        secret: String,
        totpCode: String,
    ): AuthApiResult = service.enableMfaEnrollment(enrollToken, secret, totpCode)

    suspend fun selectSite(siteId: String): Boolean {
        val active = mutableState.value as? AuthState.Active ?: return false
        if (active.session.sites.none { it.id == siteId }) return false
        val updated = active.session.copy(selectedSiteId = siteId)
        try {
            store.write(updated)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return false
        }
        publishActive(updated, active.isOffline)
        return true
    }

    fun setForeground(isForeground: Boolean) {
        foreground = isForeground
        if (!isForeground) {
            heartbeatJob?.cancel()
            heartbeatJob = null
        } else {
            startHeartbeatIfNeeded()
        }
    }

    suspend fun logout() {
        val active = mutableState.value as? AuthState.Active
        if (active != null) {
            try {
                service.logout(active.session.accessToken, active.session.refreshToken)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Local credentials must still be removed if the server is unreachable.
            }
        }
        clearLocalSession()
    }

    fun close() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private suspend fun refreshAndRestore(saved: MobileSession) {
        val response = try {
            service.refresh(saved.refreshToken)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            publishActive(saved, isOffline = true)
            return
        }
        if (response.statusCode == 401 || response.statusCode == 400) {
            clearLocalSession()
            return
        }
        val accessToken = response.payload?.token
        val refreshToken = response.payload?.refreshToken
        if (!response.isSuccessful || accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            publishActive(saved, isOffline = response.statusCode >= 500)
            return
        }

        val refreshed = saved.copy(accessToken = accessToken, refreshToken = refreshToken)
        store.write(refreshed)
        val profile = try {
            service.currentUser(refreshed.accessToken)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            publishActive(refreshed, isOffline = true)
            return
        }
        when {
            profile.isSuccessful && profile.payload != null -> applyProfile(refreshed, profile.payload)
            profile.statusCode == 401 -> clearLocalSession()
            else -> publishActive(refreshed, isOffline = profile.statusCode >= 500)
        }
    }

    private suspend fun applyProfile(saved: MobileSession, profile: AuthPayload) {
        val sites = activeSites(profile.sites)
        val selectedSiteId = saved.selectedSiteId
            ?.takeIf { id -> sites.any { it.id == id } }
            ?: sites.singleOrNull()?.id
        val updated = saved.copy(
            userId = profile.userId ?: saved.userId,
            email = profile.email ?: saved.email,
            fullName = profile.fullName ?: saved.fullName,
            role = profile.role ?: saved.role,
            airlineId = profile.airlineId ?: saved.airlineId,
            hasPasswordSet = profile.hasPasswordSet,
            mustChangePassword = profile.mustChangePassword,
            mfaEnabled = profile.mfaEnabled,
            permissions = profile.permissions,
            sites = sites,
            selectedSiteId = selectedSiteId,
            accessToken = profile.token ?: saved.accessToken,
            refreshToken = profile.refreshToken ?: saved.refreshToken,
        )
        store.write(updated)
        publishActive(updated)
    }

    private suspend fun publishActive(session: MobileSession, isOffline: Boolean = false) {
        mutableState.value = AuthState.Active(session, isOffline)
        startHeartbeatIfNeeded()
    }

    private fun startHeartbeatIfNeeded() {
        if (!foreground || heartbeatJob?.isActive == true || mutableState.value !is AuthState.Active) return
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MILLIS)
                val active = mutableState.value as? AuthState.Active ?: break
                try {
                    val result = service.heartbeat(active.session.accessToken)
                    when {
                        result.statusCode == 401 -> refreshAfterHeartbeatFailure(active.session)
                        else -> publishActive(active.session, isOffline = !result.isSuccessful)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    publishActive(active.session, isOffline = true)
                }
            }
        }
    }

    private suspend fun refreshAfterHeartbeatFailure(session: MobileSession) {
        val response = try {
            service.refresh(session.refreshToken)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            publishActive(session, isOffline = true)
            return
        }
        val accessToken = response.payload?.token
        val refreshToken = response.payload?.refreshToken
        if (response.statusCode == 401 || response.statusCode == 400) {
            clearLocalSession()
            return
        }
        if (!response.isSuccessful || accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            publishActive(session, isOffline = response.statusCode >= 500)
            return
        }

        val refreshed = session.copy(accessToken = accessToken, refreshToken = refreshToken)
        store.write(refreshed)
        val heartbeat = try {
            service.heartbeat(refreshed.accessToken)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            publishActive(refreshed, isOffline = true)
            return
        }
        if (heartbeat.statusCode == 401) {
            clearLocalSession()
        } else {
            publishActive(refreshed, isOffline = !heartbeat.isSuccessful)
        }
    }

    private suspend fun clearLocalSession() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        store.clear()
        mutableState.value = AuthState.SignedOut
    }

    private fun activeSites(sites: List<AuthSite>): List<AuthSite> =
        sites.filter { it.id.isNotBlank() && it.isActive != false }

    private companion object {
        const val HEARTBEAT_INTERVAL_MILLIS = 30_000L
    }
}