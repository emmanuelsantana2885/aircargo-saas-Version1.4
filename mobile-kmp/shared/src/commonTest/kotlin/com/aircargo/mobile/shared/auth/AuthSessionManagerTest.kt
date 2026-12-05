package com.aircargo.mobile.shared.auth

import com.aircargo.mobile.shared.network.AuthService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthSessionManagerTest {
    @Test
    fun mfaChallengeDoesNotPersistCredentials() = runTest {
        val service = FakeAuthService().apply {
            loginResult = AuthApiResult(428, AuthPayload(mfaRequired = true, message = "MFA required"))
        }
        val secureStore = MemoryKeyValueStore()
        val sessionStore = SecureSessionStore(secureStore)
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)
        manager.restore()

        assertEquals(SignInResult.MfaRequired("MFA required"), manager.signIn("ops@example.test", "secret"))
        assertNull(sessionStore.read())
        assertIs<AuthState.SignedOut>(manager.state.value)
    }

    @Test
    fun siteMustBeSelectedFromTheSessionSiteList() = runTest {
        val service = FakeAuthService().apply {
            loginResult = AuthApiResult(200, loginPayload(sites = listOf(
                AuthSite(id = "site-1", name = "North"),
                AuthSite(id = "site-2", name = "South"),
            )))
        }
        val sessionStore = SecureSessionStore(MemoryKeyValueStore())
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)
        manager.restore()

        assertEquals(SignInResult.SignedIn, manager.signIn("ops@example.test", "secret"))
        val active = assertIs<AuthState.Active>(manager.state.value)
        assertNull(active.session.selectedSiteId)
        assertFalse(manager.selectSite("unassigned"))
        assertTrue(manager.selectSite("site-2"))
        assertEquals("site-2", sessionStore.read()?.selectedSiteId)
    }

    @Test
    fun invalidRefreshExpiresTheStoredSession() = runTest {
        val sessionStore = SecureSessionStore(MemoryKeyValueStore())
        sessionStore.write(existingSession())
        val service = FakeAuthService().apply {
            currentUserResult = AuthApiResult(401, AuthPayload(error = "Expired access"))
            refreshResult = AuthApiResult(401, AuthPayload(error = "Expired refresh"))
        }
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)

        manager.restore()

        assertIs<AuthState.SignedOut>(manager.state.value)
        assertNull(sessionStore.read())
    }

    @Test
    fun validRefreshRotatesCredentialsBeforeRestoringProfile() = runTest {
        val sessionStore = SecureSessionStore(MemoryKeyValueStore())
        sessionStore.write(existingSession())
        val service = FakeAuthService().apply {
            currentUserResponses = listOf(
                AuthApiResult(401, AuthPayload(error = "Expired access")),
                AuthApiResult(200, loginPayload().copy(token = null, refreshToken = null)),
            )
            refreshResult = AuthApiResult(
                200,
                AuthPayload(token = "rotated-access", refreshToken = "rotated-refresh"),
            )
        }
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)

        manager.restore()

        val active = assertIs<AuthState.Active>(manager.state.value)
        assertEquals("rotated-access", active.session.accessToken)
        assertEquals("rotated-refresh", active.session.refreshToken)
        assertEquals("rotated-refresh", sessionStore.read()?.refreshToken)
        assertEquals(1, service.refreshCount)
    }

    @Test
    fun forcedMfaReenrollmentKeepsEnrollmentTokenOutOfStoredSession() = runTest {
        val service = FakeAuthService().apply {
            loginResult = AuthApiResult(
                200,
                loginPayload().copy(
                    mfaReenrollmentNeeded = true,
                    mfaReason = "reset",
                    enrollToken = "short-lived-enrollment-token",
                ),
            )
        }
        val sessionStore = SecureSessionStore(MemoryKeyValueStore())
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)
        manager.restore()

        assertEquals(
            SignInResult.EnrollmentRequired("short-lived-enrollment-token", "reset"),
            manager.signIn("ops@example.test", "secret", "123456"),
        )
        assertNull(sessionStore.read())
    }

    @Test
    fun networkFailureKeepsTheEncryptedSessionAvailableOffline() = runTest {
        val sessionStore = SecureSessionStore(MemoryKeyValueStore())
        sessionStore.write(existingSession())
        val service = FakeAuthService().apply { throwOnCurrentUser = true }
        val manager = AuthSessionManager(service, sessionStore, backgroundScope)

        manager.restore()

        val active = assertIs<AuthState.Active>(manager.state.value)
        assertTrue(active.isOffline)
        assertEquals("access-token", active.session.accessToken)
        assertEquals("site-1", active.session.selectedSiteId)
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun foregroundSessionSendsHeartbeatEveryThirtySeconds() = runTest {
        val service = FakeAuthService()
        val manager = AuthSessionManager(
            service = service,
            store = SecureSessionStore(MemoryKeyValueStore()),
            scope = backgroundScope,
        )
        manager.restore()
        manager.signIn("ops@example.test", "secret")
        manager.setForeground(true)

        advanceTimeBy(30_000)
        runCurrent()

        assertEquals(1, service.heartbeatCount)
        manager.setForeground(false)
    }

    private fun loginPayload(sites: List<AuthSite> = listOf(AuthSite(id = "site-1", name = "North"))) =
        AuthPayload(
            token = "access-token",
            refreshToken = "refresh-token",
            userId = "user-1",
            email = "ops@example.test",
            fullName = "Operations user",
            role = "OPERATIONS",
            permissions = listOf("CAN_SCAN_ULD"),
            sites = sites,
        )

    private fun existingSession() = MobileSession(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        userId = "user-1",
        email = "ops@example.test",
        fullName = "Operations user",
        role = "OPERATIONS",
        permissions = listOf("CAN_SCAN_ULD"),
        sites = listOf(AuthSite(id = "site-1", name = "North")),
        selectedSiteId = "site-1",
    )

    private class MemoryKeyValueStore : SecureKeyValueStore {
        private val values = mutableMapOf<String, String>()

        override suspend fun read(key: String): String? = values[key]

        override suspend fun write(key: String, value: String) {
            values[key] = value
        }

        override suspend fun remove(key: String) {
            values.remove(key)
        }
    }

    private inner class FakeAuthService : AuthService {
        var loginResult = AuthApiResult(200, loginPayload())
        var currentUserResult = AuthApiResult(200, loginPayload())
        var currentUserResponses: List<AuthApiResult>? = null
        var refreshResult = AuthApiResult(401, AuthPayload())
        var heartbeatResult = AuthApiResult(200, AuthPayload())
        var throwOnCurrentUser = false
        var heartbeatCount = 0
        var refreshCount = 0
        private var currentUserResponseIndex = 0

        override suspend fun login(email: String, password: String, totpCode: String?) = loginResult

        override suspend fun currentUser(accessToken: String): AuthApiResult {
            if (throwOnCurrentUser) throw IllegalStateException("Network unavailable")
            val responses = currentUserResponses
            if (responses != null) {
                return responses.getOrElse(currentUserResponseIndex++) { currentUserResult }
            }
            return currentUserResult
        }

        override suspend fun refresh(refreshToken: String): AuthApiResult {
            refreshCount++
            return refreshResult
        }

        override suspend fun heartbeat(accessToken: String): AuthApiResult {
            heartbeatCount++
            return heartbeatResult
        }

        override suspend fun logout(accessToken: String, refreshToken: String) = AuthApiResult(200)

        override suspend fun setupMfaEnrollment(enrollToken: String) = AuthApiResult(200, AuthPayload())

        override suspend fun enableMfaEnrollment(enrollToken: String, secret: String, totpCode: String) =
            AuthApiResult(200, AuthPayload(enrollSuccess = true))
    }
}