package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.OtpPurpose
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.SecureRandom

/**
 * One-time e-mail codes, one per (e-mail, purpose):
 *  - 6 digits, valid for 10 minutes;
 *  - a new code can be requested 60 s after the previous one (RESEND_TOO_SOON before that);
 *  - 5 wrong attempts burn the code (TOO_MANY_OTP_ATTEMPTS until a new one is issued).
 *
 * Codes live in [store] (Room in the app), so closing the app between "send" and "confirm"
 * keeps the code, its expiry, the attempt count and the resend cooldown.
 * Used or expired codes are deleted; a burned code is erased and only its lock-out is kept.
 * [now] is the app clock, so Dev Tools can fast-forward past the expiry.
 */
class OtpManager(
    private val store: OtpStore,
    private val now: () -> Long,
    private val newCode: () -> String = ::randomCode,
) {
    private val mutex = Mutex()

    private fun norm(email: String) = email.trim().lowercase()

    /** Issues (and returns) a fresh code; replaces any previous one for the same e-mail + purpose. */
    suspend fun issue(email: String, purpose: OtpPurpose): String = mutex.withLock {
        val e = norm(email)
        val t = now()
        store.get(e, purpose)?.let { if (t - it.issuedAt < RESEND_COOLDOWN_MS) throw CpException(ErrorCode.RESEND_TOO_SOON) }
        val code = newCode()
        store.put(OtpRecord(e, purpose, code, issuedAt = t, expiresAt = t + TTL_MS))
        code
    }

    /** Milliseconds until [issue] is allowed again (0 = now). */
    suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long = mutex.withLock {
        val r = store.get(norm(email), purpose) ?: return@withLock 0L
        (r.issuedAt + RESEND_COOLDOWN_MS - now()).coerceAtLeast(0L)
    }

    /** Consumes the code on success; throws INVALID_OTP / OTP_EXPIRED / TOO_MANY_OTP_ATTEMPTS otherwise. */
    suspend fun verify(email: String, purpose: OtpPurpose, code: String): Unit = mutex.withLock {
        val e = norm(email)
        val r = store.get(e, purpose) ?: throw CpException(ErrorCode.INVALID_OTP)
        if (r.failedAttempts >= MAX_ATTEMPTS) throw CpException(ErrorCode.TOO_MANY_OTP_ATTEMPTS)
        if (now() >= r.expiresAt) {
            store.delete(e, purpose)
            throw CpException(ErrorCode.OTP_EXPIRED)
        }
        if (code.trim() != r.code) {
            val failed = r.failedAttempts + 1
            if (failed >= MAX_ATTEMPTS) {
                // Burned: erase the code itself; the row only remembers the lock-out and the resend cooldown.
                store.put(r.copy(code = "", failedAttempts = failed))
                throw CpException(ErrorCode.TOO_MANY_OTP_ATTEMPTS)
            }
            store.put(r.copy(failedAttempts = failed))
            throw CpException(ErrorCode.INVALID_OTP)
        }
        store.delete(e, purpose)
    }

    /** The saved code while it is still usable (not expired, not burned), else null. */
    suspend fun peek(email: String, purpose: OtpPurpose): String? = mutex.withLock {
        val r = store.get(norm(email), purpose) ?: return@withLock null
        r.code.takeIf { it.isNotEmpty() && r.failedAttempts < MAX_ATTEMPTS && now() < r.expiresAt }
    }

    suspend fun clear(email: String, purpose: OtpPurpose) = mutex.withLock {
        store.delete(norm(email), purpose)
    }

    /** App start: drops the codes that expired while the app was closed. */
    suspend fun purgeExpired() = mutex.withLock {
        store.deleteExpired(now())
    }

    companion object {
        const val CODE_LENGTH = 6
        const val TTL_MS = 10 * 60_000L
        const val RESEND_COOLDOWN_MS = 60_000L
        const val MAX_ATTEMPTS = 5

        private val secureRandom = SecureRandom()

        fun randomCode(): String = secureRandom.nextInt(1_000_000).toString().padStart(CODE_LENGTH, '0')
    }
}
