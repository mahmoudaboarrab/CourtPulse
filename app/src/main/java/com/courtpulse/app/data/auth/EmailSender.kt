package com.courtpulse.app.data.auth

import android.util.Log
import com.courtpulse.app.domain.OtpPurpose
import javax.inject.Inject
import javax.inject.Singleton

/** Delivers the auth e-mails (verification + password reset codes). */
interface EmailSender {
    suspend fun sendOtp(to: String, purpose: OtpPurpose, code: String, validMinutes: Int)
}

/**
 * FAKE: no e-mail leaves the device, the code is written to logcat instead:
 *   adb logcat -s CourtPulseMail
 * To send real e-mails, implement [EmailSender] (or move OTPs to a backend such as Firebase Auth /
 * an SMTP or SendGrid/Mailgun API) and change the binding in di/Modules.kt.
 */
@Singleton
class LogcatEmailSender @Inject constructor() : EmailSender {
    override suspend fun sendOtp(to: String, purpose: OtpPurpose, code: String, validMinutes: Int) {
        Log.i(TAG, "[FAKE EMAIL] to=$to purpose=$purpose code=$code (valid $validMinutes min)")
    }

    companion object {
        const val TAG = "CourtPulseMail"
    }
}
