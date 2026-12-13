package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.OtpPurpose

// ═══════════════════════════════════════════════════════════════════════════════════════════════
// TODO(backend): EVERYTHING IN THIS FILE IS A TEMPORARY PLACEHOLDER.
// The backend has no OTP route yet and no JSON sample was given, so nothing here is a real
// route, field name or value. Do NOT serialize these classes as-is: when the backend team sends
// the route + request/response JSON samples, replace this file (and only this file) with the
// real shape, write the HTTP OtpTransport in Phase 6, then flip USE_REMOTE_OTP in di/Modules.kt.
// ═══════════════════════════════════════════════════════════════════════════════════════════════

object OtpApi {
    /** TODO(backend): unconfirmed placeholder. One route (relative to `api/v1`) for every OTP action. */
    const val ROUTE = "auth/otp"
}

/** TODO(backend): the "action" values are placeholders until the backend confirms them. */
enum class OtpAction(val wire: String) {
    SEND("send"),
    RESEND("resend"),
    VERIFY("verify"),
    CHANGE_EMAIL("change_email"),
    SET_NEW_PASSWORD("set_new_password"),
}

/**
 * TODO(backend): temporary request shape (Kotlin names only, NOT JSON keys).
 * [code] is set for VERIFY / SET_NEW_PASSWORD, [newEmail] for CHANGE_EMAIL, [fresh] (the new password)
 * for SET_NEW_PASSWORD.
 */
data class OtpRequest(
    val action: OtpAction,
    val email: String,
    val purpose: OtpPurpose,
    val code: String? = null,
    val newEmail: String? = null,
    val fresh: String? = null,
) {
    /** Never print the code or the new password (logs, crash reports). */
    override fun toString(): String =
        "OtpRequest(action=$action, email=$email, purpose=$purpose, code=${mask(code)}, newEmail=$newEmail, fresh=${mask(fresh)})"

    private fun mask(v: String?) = if (v == null) "null" else "***"
}

/**
 * TODO(backend): temporary response shape. null [error] = success.
 * The real transport must map the backend status/body to an [ErrorCode] (INVALID_OTP, OTP_EXPIRED,
 * TOO_MANY_OTP_ATTEMPTS, RESEND_TOO_SOON, NOT_FOUND, EMAIL_ALREADY_EXISTS, ...); network failures = NETWORK.
 */
data class OtpResponse(val error: ErrorCode? = null)

/** The HTTP call itself. Phase 6 implements it with the real network client. */
fun interface OtpTransport {
    suspend fun post(route: String, request: OtpRequest): OtpResponse
}

/** No network library in the app yet: every remote OTP call fails with NETWORK. */
object NotConnectedOtpTransport : OtpTransport {
    override suspend fun post(route: String, request: OtpRequest): OtpResponse = throw CpException(ErrorCode.NETWORK)
}
