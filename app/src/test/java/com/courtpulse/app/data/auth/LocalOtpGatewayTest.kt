package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.OtpPurpose
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class LocalOtpGatewayTest {
    private data class Mail(val to: String, val purpose: OtpPurpose, val code: String, val minutes: Int)

    private class RecordingMail : EmailSender {
        val sent = mutableListOf<Mail>()
        override suspend fun sendOtp(to: String, purpose: OtpPurpose, code: String, validMinutes: Int) {
            sent += Mail(to, purpose, code, validMinutes)
        }
    }

    private var t = 1_000_000L
    private var codes = 0
    private val mail = RecordingMail()
    private val otps = OtpManager(MemoryOtpStore(), now = { t }, newCode = { (200000 + ++codes).toString() })
    private val gateway = LocalOtpGateway(otps, mail)
    private val email = "player@test.com"

    private suspend fun expect(code: ErrorCode, block: suspend () -> Unit) {
        try {
            block()
            fail("expected $code")
        } catch (e: CpException) {
            assertEquals(code, e.code)
        }
    }

    @Test fun sendMailsACodeValidForTenMinutes() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        assertEquals(Mail(email, OtpPurpose.VERIFY_EMAIL, "200001", 10), mail.sent.single())
        assertEquals("200001", gateway.peekCode(email, OtpPurpose.VERIFY_EMAIL))
    }

    @Test fun resendRespectsTheCooldown() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        expect(ErrorCode.RESEND_TOO_SOON) { gateway.resend(email, OtpPurpose.VERIFY_EMAIL) }
        assertEquals(OtpManager.RESEND_COOLDOWN_MS, gateway.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL))
        t += OtpManager.RESEND_COOLDOWN_MS
        gateway.resend(email, OtpPurpose.VERIFY_EMAIL)
        assertEquals("200002", mail.sent.last().code)
        // The new code restarts the cooldown.
        assertEquals(OtpManager.RESEND_COOLDOWN_MS, gateway.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL))
    }

    @Test fun verifyConsumesTheCode() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "200001")
        expect(ErrorCode.INVALID_OTP) { gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "200001") }
    }

    @Test fun wrongCodeIsRejected() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        expect(ErrorCode.INVALID_OTP) { gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "999999") }
    }

    @Test fun changeEmailDropsTheOldCodeAndMailsTheNewEmail() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        gateway.changeEmail(email, "new@test.com")
        assertNull(gateway.peekCode(email, OtpPurpose.VERIFY_EMAIL))
        assertEquals(Mail("new@test.com", OtpPurpose.VERIFY_EMAIL, "200002", 10), mail.sent.last())
        expect(ErrorCode.INVALID_OTP) { gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "200001") }
    }

    @Test fun setNewPasswordNeedsTheResetCode() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        // A sign-up code is not a reset code.
        expect(ErrorCode.INVALID_OTP) { gateway.setNewPassword(email, "200001", "New@12345") }
        gateway.send(email, OtpPurpose.RESET_PASSWORD)
        gateway.setNewPassword(email, "200002", "New@12345")
        expect(ErrorCode.INVALID_OTP) { gateway.setNewPassword(email, "200002", "New@12345") }
    }
}
