package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.data.db.UserDao
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.domain.AuthRules
import com.courtpulse.app.domain.OtpPurpose
import com.courtpulse.app.domain.SignUpForm
import java.util.UUID

/** The slice of the users table the auth flow needs (Room in the app, an in-memory map in tests). */
interface AuthUserStore {
    suspend fun byEmail(email: String): UserEntity?
    suspend fun insert(user: UserEntity)
    suspend fun update(user: UserEntity)
}

/** Room-backed [AuthUserStore]. */
class RoomAuthUserStore(private val dao: UserDao) : AuthUserStore {
    override suspend fun byEmail(email: String): UserEntity? = dao.byEmail(email)
    override suspend fun insert(user: UserEntity) = dao.insert(user)
    override suspend fun update(user: UserEntity) = dao.update(user)
}

/**
 * All e-mail/password auth rules, without Android dependencies (unit-tested in AuthEngineTest).
 * Sessions, network simulation and notifications stay in FakeAuthRepository.
 */
class AuthEngine(
    private val users: AuthUserStore,
    private val otps: OtpManager,
    private val mail: EmailSender,
    private val now: () -> Long,
    private val newUserId: () -> String = { "u_" + UUID.randomUUID().toString().take(8) },
    private val hasher: (String) -> String = PasswordHasher::hash,
    private val matcher: (String, String?) -> Boolean = PasswordHasher::verify,
) {
    /** Creates an unverified player account and e-mails the verification code. */
    suspend fun signUp(form: SignUpForm): UserEntity {
        AuthRules.validateSignUp(form)?.let(::fail)
        val email = AuthRules.normalizeEmail(form.email)
        val name = form.fullName.trim().take(AuthRules.MAX_NAME_LENGTH)
        val existing = users.byEmail(email)
        val user = when {
            existing == null -> UserEntity(
                id = newUserId(), name = name, email = email, phone = null,
                isOwner = false, isAdmin = false, bannedUntil = null, createdAt = now(),
                passwordHash = hasher(form.typed), emailVerified = false, avatarUri = null, avatarPromptDone = false,
            ).also { users.insert(it) }
            // Unfinished sign-up with the same e-mail: start over with the new details.
            !existing.emailVerified -> existing.copy(name = name, passwordHash = hasher(form.typed)).also { users.update(it) }
            else -> fail(ErrorCode.EMAIL_ALREADY_EXISTS)
        }
        // A repeated sign-up keeps the code that was already sent while it is still valid.
        ensureCode(email, OtpPurpose.VERIFY_EMAIL)
        return user
    }

    suspend fun verifyEmail(email: String, code: String): UserEntity {
        val e = AuthRules.normalizeEmail(email)
        val user = users.byEmail(e) ?: fail(ErrorCode.INVALID_OTP)
        if (user.emailVerified) return user
        otps.verify(e, OtpPurpose.VERIFY_EMAIL, code)
        return user.copy(emailVerified = true).also { users.update(it) }
    }

    suspend fun resendVerificationCode(email: String) {
        val e = AuthRules.normalizeEmail(email)
        val user = users.byEmail(e) ?: fail(ErrorCode.NOT_FOUND)
        if (user.emailVerified) fail(ErrorCode.INVALID_STATE)
        sendCode(e, OtpPurpose.VERIFY_EMAIL)
    }

    /** Back on the code screen (e.g. the app was closed meanwhile): reuses the saved code while it is valid. */
    suspend fun continueVerification(email: String) {
        val e = AuthRules.normalizeEmail(email)
        val user = users.byEmail(e) ?: fail(ErrorCode.NOT_FOUND)
        if (!user.emailVerified) ensureCode(e, OtpPurpose.VERIFY_EMAIL)
    }

    /** "Change e-mail" on the verification screen: moves the unverified account to [newEmail] and sends a new code. */
    suspend fun changeSignUpEmail(currentEmail: String, newEmail: String): UserEntity {
        if (!AuthRules.isValidEmail(newEmail)) fail(ErrorCode.INVALID_EMAIL_FORMAT)
        val old = AuthRules.normalizeEmail(currentEmail)
        val new = AuthRules.normalizeEmail(newEmail)
        val user = users.byEmail(old) ?: fail(ErrorCode.NOT_FOUND)
        if (user.emailVerified) fail(ErrorCode.INVALID_STATE)
        if (new == old) return user
        if (users.byEmail(new) != null) fail(ErrorCode.EMAIL_ALREADY_EXISTS)
        otps.clear(old, OtpPurpose.VERIFY_EMAIL)
        val moved = user.copy(email = new).also { users.update(it) }
        sendCode(new, OtpPurpose.VERIFY_EMAIL)
        return moved
    }

    /** EMAIL_NOT_VERIFIED is only reported after a correct password, so it never leaks which e-mails exist. */
    suspend fun signIn(email: String, typed: String): UserEntity {
        if (!AuthRules.isValidEmail(email)) fail(ErrorCode.INVALID_EMAIL_FORMAT)
        val user = users.byEmail(AuthRules.normalizeEmail(email))
        if (user == null || !matcher(typed, user.passwordHash)) fail(ErrorCode.INVALID_CREDENTIALS)
        if (!user.emailVerified) fail(ErrorCode.EMAIL_NOT_VERIFIED)
        return user
    }

    /** Returns false (and sends nothing) for an unknown e-mail; the UI shows the same message either way. */
    suspend fun requestPasswordReset(email: String): Boolean {
        if (!AuthRules.isValidEmail(email)) fail(ErrorCode.INVALID_EMAIL_FORMAT)
        val e = AuthRules.normalizeEmail(email)
        users.byEmail(e) ?: return false
        sendCode(e, OtpPurpose.RESET_PASSWORD)
        return true
    }

    /** Password rules are checked before the code, so typos in the password don't burn OTP attempts. */
    suspend fun resetPassword(email: String, code: String, fresh: String, again: String): UserEntity {
        AuthRules.checkNewPassword(fresh, again)?.let(::fail)
        val e = AuthRules.normalizeEmail(email)
        val user = users.byEmail(e) ?: fail(ErrorCode.INVALID_OTP)
        otps.verify(e, OtpPurpose.RESET_PASSWORD, code)
        // The code proves the mailbox, so the e-mail is verified too.
        return user.copy(passwordHash = hasher(fresh), emailVerified = true).also { users.update(it) }
    }

    suspend fun signInWithGoogle(name: String, email: String): UserEntity {
        val e = AuthRules.normalizeEmail(email)
        val existing = users.byEmail(e)
        return when {
            existing == null -> UserEntity(
                id = newUserId(), name = name.trim().take(AuthRules.MAX_NAME_LENGTH), email = e, phone = null,
                isOwner = false, isAdmin = false, bannedUntil = null, createdAt = now(),
                passwordHash = null, emailVerified = true, avatarUri = null, avatarPromptDone = false,
            ).also { users.insert(it) }
            // Google proves the mailbox: drop a password set by an unfinished sign-up nobody verified.
            !existing.emailVerified -> existing.copy(emailVerified = true, passwordHash = null).also { users.update(it) }
            else -> existing
        }
    }

    suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long =
        otps.resendRemainingMs(AuthRules.normalizeEmail(email), purpose)

    suspend fun peekCode(email: String, purpose: OtpPurpose): String? = otps.peek(AuthRules.normalizeEmail(email), purpose)

    /** Keeps a still-valid saved code; sends a new one only when none is left and the cooldown is over. */
    private suspend fun ensureCode(email: String, purpose: OtpPurpose) {
        if (otps.peek(email, purpose) == null && otps.resendRemainingMs(email, purpose) == 0L) sendCode(email, purpose)
    }

    private suspend fun sendCode(email: String, purpose: OtpPurpose) {
        val code = otps.issue(email, purpose)
        mail.sendOtp(email, purpose, code, (OtpManager.TTL_MS / 60_000L).toInt())
    }

    private fun fail(code: ErrorCode): Nothing = throw CpException(code)
}
