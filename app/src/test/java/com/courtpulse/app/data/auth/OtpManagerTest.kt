package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.OtpPurpose
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OtpManagerTest {
    private var t = 1_000_000L
    private var n = 0
    private val store = MemoryOtpStore()
    private fun manager() = OtpManager(store, now = { t }, newCode = { (++n).toString().padStart(6, '0') })
    private val otp = manager()
    private val email = "player@test.com"
    private val verify = OtpPurpose.VERIFY_EMAIL

    private suspend fun expect(code: ErrorCode, block: suspend () -> Unit) {
        try {
            block()
            fail("expected $code")
        } catch (e: CpException) {
            assertEquals(code, e.code)
        }
    }

    @Test fun randomCodesHaveSixDigits() {
        repeat(50) { assertTrue(OtpManager.randomCode().matches(Regex("\\d{6}"))) }
    }

    @Test fun correctCodeWorksOnceOnly() = runTest {
        val code = otp.issue(email, verify)
        otp.verify(" Player@Test.com ", verify, code)
        expect(ErrorCode.INVALID_OTP) { otp.verify(email, verify, code) }
    }

    @Test fun codeExpiresAfterTenMinutes() = runTest {
        val code = otp.issue(email, verify)
        t += OtpManager.TTL_MS
        expect(ErrorCode.OTP_EXPIRED) { otp.verify(email, verify, code) }
        assertNull(otp.peek(email, verify))
    }

    @Test fun fiveWrongAttemptsBurnTheCode() = runTest {
        val code = otp.issue(email, verify)
        repeat(OtpManager.MAX_ATTEMPTS - 1) { expect(ErrorCode.INVALID_OTP) { otp.verify(email, verify, "999999") } }
        expect(ErrorCode.TOO_MANY_OTP_ATTEMPTS) { otp.verify(email, verify, "999999") }
        // Even the right code is refused until a new one is issued.
        expect(ErrorCode.TOO_MANY_OTP_ATTEMPTS) { otp.verify(email, verify, code) }
        t += OtpManager.RESEND_COOLDOWN_MS
        otp.verify(email, verify, otp.issue(email, verify))
    }

    @Test fun resendIsBlockedForSixtySeconds() = runTest {
        assertEquals(0L, otp.resendRemainingMs(email, verify))
        otp.issue(email, verify)
        t += 15_000
        assertEquals(45_000L, otp.resendRemainingMs(email, verify))
        expect(ErrorCode.RESEND_TOO_SOON) { otp.issue(email, verify) }
        t += 45_000
        assertEquals(0L, otp.resendRemainingMs(email, verify))
        val second = otp.issue(email, verify)
        assertEquals(second, otp.peek(email, verify))
    }

    @Test fun purposesAreIndependent() = runTest {
        val v = otp.issue(email, OtpPurpose.VERIFY_EMAIL)
        val r = otp.issue(email, OtpPurpose.RESET_PASSWORD)
        expect(ErrorCode.INVALID_OTP) { otp.verify(email, OtpPurpose.RESET_PASSWORD, v) }
        otp.verify(email, OtpPurpose.RESET_PASSWORD, r)
        otp.verify(email, OtpPurpose.VERIFY_EMAIL, v)
    }

    @Test fun codeSurvivesAppRestart() = runTest {
        val code = otp.issue(email, verify)
        t += 20_000
        // The app is closed: the new process builds a new manager over the same saved codes.
        val reopened = manager()
        assertEquals(code, reopened.peek(email, verify))
        assertEquals(40_000L, reopened.resendRemainingMs(email, verify))
        expect(ErrorCode.RESEND_TOO_SOON) { reopened.issue(email, verify) }
        reopened.verify(email, verify, code)
        // A used code is deleted from storage.
        assertTrue(store.rows.isEmpty())
    }

    @Test fun expiredCodesAreDeletedFromStorage() = runTest {
        otp.issue(email, verify)
        otp.issue(email, OtpPurpose.RESET_PASSWORD)
        t += OtpManager.TTL_MS
        expect(ErrorCode.OTP_EXPIRED) { otp.verify(email, verify, "000001") }
        assertEquals(1, store.rows.size)
        // App start clears whatever expired while the app was closed.
        otp.purgeExpired()
        assertTrue(store.rows.isEmpty())
    }

    @Test fun burnedCodeIsErasedFromStorage() = runTest {
        otp.issue(email, verify)
        repeat(OtpManager.MAX_ATTEMPTS) { runCatching { otp.verify(email, verify, "999999") } }
        val row = store.rows.values.single()
        assertEquals("", row.code)
        assertEquals(OtpManager.MAX_ATTEMPTS, row.failedAttempts)
        assertNull(manager().peek(email, verify))
    }
}
