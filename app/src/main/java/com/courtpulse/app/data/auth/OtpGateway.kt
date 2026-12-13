package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.domain.OtpPurpose

/**
 * Every e-mail OTP operation of the auth flow (sign-up verification + forgot password) goes through here.
 *  - [LocalOtpGateway] (default): codes in Room via [OtpManager], mailed by [EmailSender] (logcat today).
 *  - [RemoteOtpGateway]: one backend route with an "action" field; route + request/response live in OtpApi.kt (TODO).
 * Switching = the `USE_REMOTE_OTP` flag in di/Modules.kt + OtpApi.kt.
 *
 * E-mails passed in are already normalized by [AuthEngine]. Errors are [CpException]s with the same codes
 * in both implementations (INVALID_OTP, OTP_EXPIRED, TOO_MANY_OTP_ATTEMPTS, RESEND_TOO_SOON, NETWORK).
 */
interface OtpGateway {
    /** Sends a fresh code to [email] for [purpose] (sign-up / forgot password). RESEND_TOO_SOON inside the cooldown. */
    suspend fun send(email: String, purpose: OtpPurpose)

    /** "Resend code" button: a fresh code replacing the previous one. RESEND_TOO_SOON inside the cooldown. */
    suspend fun resend(email: String, purpose: OtpPurpose)

    /** Checks and consumes the code. INVALID_OTP / OTP_EXPIRED / TOO_MANY_OTP_ATTEMPTS. */
    suspend fun verify(email: String, purpose: OtpPurpose, code: String)

    /** "Change e-mail" on the verification screen: drops the old e-mail's code and sends one to [newEmail]. */
    suspend fun changeEmail(oldEmail: String, newEmail: String)

    /**
     * Forgot password, last step: checks + consumes the RESET_PASSWORD code for the new password [fresh].
     * Local: only the code is checked here; [AuthEngine] stores the new password hash.
     * Remote: the backend checks the code and sets the password in the same call.
     */
    suspend fun setNewPassword(email: String, code: String, fresh: String)

    /** Milliseconds until [resend] is allowed again (0 = now). Remote: 0 until the backend exposes it. */
    suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long

    /** The still-valid saved code (debug helper / "keep the code already sent"), else null. Remote: always null. */
    suspend fun peekCode(email: String, purpose: OtpPurpose): String?
}

/** Default: the current on-device behaviour, unchanged (codes in Room, 10 min TTL, 60 s cooldown, 5 attempts). */
class LocalOtpGateway(
    private val otps: OtpManager,
    private val mail: EmailSender,
) : OtpGateway {
    override suspend fun send(email: String, purpose: OtpPurpose) = issueAndMail(email, purpose)

    override suspend fun resend(email: String, purpose: OtpPurpose) = issueAndMail(email, purpose)

    override suspend fun verify(email: String, purpose: OtpPurpose, code: String) = otps.verify(email, purpose, code)

    override suspend fun changeEmail(oldEmail: String, newEmail: String) {
        otps.clear(oldEmail, OtpPurpose.VERIFY_EMAIL)
        issueAndMail(newEmail, OtpPurpose.VERIFY_EMAIL)
    }

    override suspend fun setNewPassword(email: String, code: String, fresh: String) =
        otps.verify(email, OtpPurpose.RESET_PASSWORD, code)

    override suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long = otps.resendRemainingMs(email, purpose)

    override suspend fun peekCode(email: String, purpose: OtpPurpose): String? = otps.peek(email, purpose)

    private suspend fun issueAndMail(email: String, purpose: OtpPurpose) {
        val code = otps.issue(email, purpose)
        mail.sendOtp(email, purpose, code, (OtpManager.TTL_MS / 60_000L).toInt())
    }
}

/**
 * Backend OTP: every operation = one POST to [OtpApi.ROUTE] with an [OtpAction].
 * The request/response shape is TEMPORARY (see OtpApi.kt). No network library yet: [transport] is
 * [NotConnectedOtpTransport] (always NETWORK) until Phase 6 plugs a real HTTP client into [OtpTransport].
 */
class RemoteOtpGateway(private val transport: OtpTransport) : OtpGateway {
    override suspend fun send(email: String, purpose: OtpPurpose) =
        call(OtpRequest(OtpAction.SEND, email, purpose))

    override suspend fun resend(email: String, purpose: OtpPurpose) =
        call(OtpRequest(OtpAction.RESEND, email, purpose))

    override suspend fun verify(email: String, purpose: OtpPurpose, code: String) =
        call(OtpRequest(OtpAction.VERIFY, email, purpose, code = code.trim()))

    override suspend fun changeEmail(oldEmail: String, newEmail: String) =
        call(OtpRequest(OtpAction.CHANGE_EMAIL, oldEmail, OtpPurpose.VERIFY_EMAIL, newEmail = newEmail))

    override suspend fun setNewPassword(email: String, code: String, fresh: String) =
        call(OtpRequest(OtpAction.SET_NEW_PASSWORD, email, OtpPurpose.RESET_PASSWORD, code = code.trim(), fresh = fresh))

    // TODO(backend): read the cooldown from the server response once its shape is known.
    override suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long = 0L

    /** Codes never come back from the server. */
    override suspend fun peekCode(email: String, purpose: OtpPurpose): String? = null

    private suspend fun call(request: OtpRequest) {
        val response = transport.post(OtpApi.ROUTE, request)
        response.error?.let { throw CpException(it) }
    }
}
