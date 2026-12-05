package com.aircargo.mobile.shared.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthSite(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val country: String? = null,
    @SerialName("isActive") val isActive: Boolean? = null,
)

@Serializable
data class MobileSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val role: String,
    val airlineId: String? = null,
    val hasPasswordSet: Boolean = true,
    val mustChangePassword: Boolean = false,
    val mfaEnabled: Boolean = false,
    val permissions: List<String> = emptyList(),
    val sites: List<AuthSite> = emptyList(),
    val selectedSiteId: String? = null,
)

@Serializable
data class AuthPayload(
    val token: String? = null,
    val refreshToken: String? = null,
    val userId: String? = null,
    val email: String? = null,
    val fullName: String? = null,
    val role: String? = null,
    val airlineId: String? = null,
    val hasPasswordSet: Boolean = true,
    val mustChangePassword: Boolean = false,
    val mfaEnabled: Boolean = false,
    val permissions: List<String> = emptyList(),
    val sites: List<AuthSite> = emptyList(),
    val mfaRequired: Boolean = false,
    val mfaEnrollmentRequired: Boolean = false,
    val mfaReenrollmentNeeded: Boolean = false,
    val mfaReason: String? = null,
    val enrollToken: String? = null,
    val secret: String? = null,
    val otpAuthUrl: String? = null,
    val enrollSuccess: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

data class AuthApiResult(
    val statusCode: Int,
    val payload: AuthPayload? = null,
) {
    val isSuccessful: Boolean get() = statusCode in 200..299
}

sealed interface SignInResult {
    data object SignedIn : SignInResult
    data class MfaRequired(val message: String? = null) : SignInResult
    data class EnrollmentRequired(
        val enrollToken: String,
        val reason: String? = null,
    ) : SignInResult

    data class Rejected(val message: String) : SignInResult
}