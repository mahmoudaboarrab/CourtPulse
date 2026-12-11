package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.domain.OtpPurpose
import com.courtpulse.app.domain.SignUpForm
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AuthEngineTest {
    private class MemoryUsers : AuthUserStore {
        val rows = mutableMapOf<String, UserEntity>()
        override suspend fun byEmail(email: String) = rows.values.firstOrNull { it.email.equals(email, ignoreCase = true) }
        override suspend fun insert(user: UserEntity) { rows[user.id] = user }
        override suspend fun update(user: UserEntity) { rows[user.id] = user }
    }

    private data class Mail(val to: String, val purpose: OtpPurpose, val code: String)

    private class RecordingMail : EmailSender {
        val sent = mutableListOf<Mail>()
        override suspend fun sendOtp(to: String, purpose: OtpPurpose, code: String, validMinutes: Int) {
            sent += Mail(to, purpose, code)
        }
    }

    private var t = 5_000_000L
    private var codes = 0
    private var ids = 0
    private val users = MemoryUsers()
    private val mail = RecordingMail()
    private val otpStore = MemoryOtpStore()
    private val engine = newEngine()

    /** A new engine + OTP manager over the same users and saved codes = the app after a restart. */
    private fun newEngine() = AuthEngine(
        users, OtpManager(otpStore, now = { t }, newCode = { (100000 + ++codes).toString() }), mail, now = { t },
        newUserId = { "u_${++ids}" },
        // Cheap stand-in hash: PBKDF2 itself is covered by PasswordHasherTest.
        hasher = { "h:$it" }, matcher = { p, h -> h == "h:$p" },
    )

    private val good = "Test@1234"
    private val other = "Other@5678"
    private val email = "player@test.com"

    private suspend fun expect(code: ErrorCode, block: suspend () -> Unit) {
        try {
            block()
            fail("expected $code")
        } catch (e: CpException) {
            assertEquals(code, e.code)
        }
    }

    private suspend fun signUp(e: String = email) = engine.signUp(SignUpForm("Ahmed Tarek", e, good, good))
    private fun lastCode() = mail.sent.last().code

    @Test fun signUpCreatesAnUnverifiedPlayerAndMailsACode() = runTest {
        val u = signUp(" Player@Test.com ")
        assertEquals(email, u.email)
        assertFalse(u.emailVerified)
        assertFalse(u.isOwner)
        assertNull(u.phone)
        assertFalse(u.avatarPromptDone)
        assertEquals(Mail(email, OtpPurpose.VERIFY_EMAIL, "100001"), mail.sent.single())
    }

    @Test fun invalidSignUpIsRejectedBeforeAnythingIsStored() = runTest {
        expect(ErrorCode.INVALID_EMAIL_FORMAT) { engine.signUp(SignUpForm("Ahmed", "nope", good, good)) }
        expect(ErrorCode.WEAK_PASSWORD) { engine.signUp(SignUpForm("Ahmed", email, "weak", "weak")) }
        expect(ErrorCode.PASSWORDS_DONT_MATCH) { engine.signUp(SignUpForm("Ahmed", email, good, other)) }
        assertTrue(users.rows.isEmpty())
        assertTrue(mail.sent.isEmpty())
    }

    @Test fun verifiedEmailCannotSignUpAgain() = runTest {
        signUp()
        engine.verifyEmail(email, lastCode())
        expect(ErrorCode.EMAIL_ALREADY_EXISTS) { signUp("PLAYER@test.com") }
    }

    @Test fun signInNeedsAVerifiedEmailAndTheRightPassword() = runTest {
        signUp()
        // Wrong password says nothing about verification.
        expect(ErrorCode.INVALID_CREDENTIALS) { engine.signIn(email, other) }
        expect(ErrorCode.EMAIL_NOT_VERIFIED) { engine.signIn(email, good) }
        expect(ErrorCode.INVALID_OTP) { engine.verifyEmail(email, "000000") }
        assertTrue(engine.verifyEmail(email, lastCode()).emailVerified)
        assertEquals("u_1", engine.signIn("Player@Test.com", good).id)
    }

    @Test fun unknownOrMalformedEmailCannotSignIn() = runTest {
        expect(ErrorCode.INVALID_CREDENTIALS) { engine.signIn("ghost@test.com", good) }
        expect(ErrorCode.INVALID_EMAIL_FORMAT) { engine.signIn("ghost", good) }
    }

    @Test fun verificationCodeResendWaitsSixtySeconds() = runTest {
        signUp()
        expect(ErrorCode.RESEND_TOO_SOON) { engine.resendVerificationCode(email) }
        assertEquals(OtpManager.RESEND_COOLDOWN_MS, engine.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL))
        t += OtpManager.RESEND_COOLDOWN_MS
        engine.resendVerificationCode(email)
        assertEquals(2, mail.sent.size)
        // Only the newest code is valid.
        expect(ErrorCode.INVALID_OTP) { engine.verifyEmail(email, mail.sent.first().code) }
        engine.verifyEmail(email, lastCode())
    }

    @Test fun expiredVerificationCodeIsRefused() = runTest {
        signUp()
        val code = lastCode()
        t += OtpManager.TTL_MS
        expect(ErrorCode.OTP_EXPIRED) { engine.verifyEmail(email, code) }
    }

    @Test fun changeEmailMovesTheUnverifiedAccount() = runTest {
        signUp()
        val oldCode = lastCode()
        val moved = engine.changeSignUpEmail(email, "new@test.com")
        assertEquals("new@test.com", moved.email)
        assertEquals("new@test.com", mail.sent.last().to)
        expect(ErrorCode.INVALID_OTP) { engine.verifyEmail("new@test.com", oldCode) }
        engine.verifyEmail("new@test.com", lastCode())
        assertEquals("u_1", engine.signIn("new@test.com", good).id)
        expect(ErrorCode.INVALID_CREDENTIALS) { engine.signIn(email, good) }
    }

    @Test fun passwordResetReplacesThePassword() = runTest {
        signUp()
        engine.verifyEmail(email, lastCode())
        assertTrue(engine.requestPasswordReset(email))
        assertEquals(OtpPurpose.RESET_PASSWORD, mail.sent.last().purpose)
        engine.resetPassword(email, lastCode(), other, other)
        expect(ErrorCode.INVALID_CREDENTIALS) { engine.signIn(email, good) }
        assertEquals("u_1", engine.signIn(email, other).id)
    }

    @Test fun invalidNewPasswordDoesNotUseUpTheResetCode() = runTest {
        signUp()
        engine.requestPasswordReset(email)
        val code = lastCode()
        repeat(OtpManager.MAX_ATTEMPTS + 1) { expect(ErrorCode.WEAK_PASSWORD) { engine.resetPassword(email, code, "weak", "weak") } }
        expect(ErrorCode.PASSWORDS_DONT_MATCH) { engine.resetPassword(email, code, other, good) }
        // The code still works, and it also proves the mailbox.
        assertTrue(engine.resetPassword(email, code, other, other).emailVerified)
    }

    @Test fun resetForUnknownEmailSendsNothing() = runTest {
        assertFalse(engine.requestPasswordReset("ghost@test.com"))
        assertTrue(mail.sent.isEmpty())
        expect(ErrorCode.INVALID_EMAIL_FORMAT) { engine.requestPasswordReset("ghost") }
    }

    @Test fun googleSignInMarksTheEmailVerified() = runTest {
        signUp()
        val u = engine.signInWithGoogle("Ahmed", "PLAYER@test.com")
        assertEquals("u_1", u.id)
        assertTrue(u.emailVerified)
        assertNull(u.passwordHash)
        val fresh = engine.signInWithGoogle("Sara", "sara@gmail.com")
        assertTrue(fresh.emailVerified)
        assertFalse(fresh.avatarPromptDone)
    }

    @Test fun pendingVerificationSurvivesAppRestart() = runTest {
        signUp()
        val code = lastCode()
        t += 30_000
        val reopened = newEngine()
        // Back on the code screen: the saved code is reused, nothing new is mailed.
        reopened.continueVerification(email)
        assertEquals(1, mail.sent.size)
        assertEquals(30_000L, reopened.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL))
        assertTrue(reopened.verifyEmail(email, code).emailVerified)
    }

    @Test fun continueVerificationSendsANewCodeOnlyWhenNoneIsLeft() = runTest {
        signUp()
        engine.continueVerification(email)
        assertEquals(1, mail.sent.size)
        t += OtpManager.TTL_MS
        engine.continueVerification(email)
        assertEquals(2, mail.sent.size)
        engine.verifyEmail(email, lastCode())
    }
}
