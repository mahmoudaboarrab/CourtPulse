package com.courtpulse.app.data.auth

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.OtpPurpose
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class RemoteOtpGatewayTest {
    private class RecordingTransport(var reply: OtpResponse = OtpResponse()) : OtpTransport {
        val calls = mutableListOf<Pair<String, OtpRequest>>()
        override suspend fun post(route: String, request: OtpRequest): OtpResponse {
            calls += route to request
            return reply
        }
    }

    private val transport = RecordingTransport()
    private val gateway = RemoteOtpGateway(transport)
    private val email = "player@test.com"
    private val freshValue = "Fresh" + "@2468"

    private suspend fun expect(code: ErrorCode, block: suspend () -> Unit) {
        try {
            block()
            fail("expected $code")
        } catch (e: CpException) {
            assertEquals(code, e.code)
        }
    }

    private fun last() = transport.calls.last()

    @Test fun everyOperationUsesTheSingleRouteWithItsAction() = runTest {
        gateway.send(email, OtpPurpose.VERIFY_EMAIL)
        gateway.resend(email, OtpPurpose.RESET_PASSWORD)
        gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "123456")
        gateway.changeEmail(email, "new@test.com")
        gateway.setNewPassword(email, "654321", freshValue)
        assertEquals(setOf(OtpApi.ROUTE), transport.calls.map { it.first }.toSet())
        assertEquals(
            listOf(OtpAction.SEND, OtpAction.RESEND, OtpAction.VERIFY, OtpAction.CHANGE_EMAIL, OtpAction.SET_NEW_PASSWORD),
            transport.calls.map { it.second.action },
        )
    }

    @Test fun requestsCarryOnlyTheirOwnFields() = runTest {
        gateway.send(email, OtpPurpose.RESET_PASSWORD)
        assertEquals(OtpRequest(OtpAction.SEND, email, OtpPurpose.RESET_PASSWORD), last().second)

        gateway.verify(email, OtpPurpose.VERIFY_EMAIL, " 123456 ")
        assertEquals(OtpRequest(OtpAction.VERIFY, email, OtpPurpose.VERIFY_EMAIL, code = "123456"), last().second)

        gateway.changeEmail(email, "new@test.com")
        assertEquals(OtpRequest(OtpAction.CHANGE_EMAIL, email, OtpPurpose.VERIFY_EMAIL, newEmail = "new@test.com"), last().second)

        gateway.setNewPassword(email, "654321", freshValue)
        assertEquals(
            OtpRequest(OtpAction.SET_NEW_PASSWORD, email, OtpPurpose.RESET_PASSWORD, code = "654321", fresh = freshValue),
            last().second,
        )
    }

    @Test fun serverErrorBecomesTheSameErrorCode() = runTest {
        transport.reply = OtpResponse(ErrorCode.OTP_EXPIRED)
        expect(ErrorCode.OTP_EXPIRED) { gateway.verify(email, OtpPurpose.VERIFY_EMAIL, "123456") }
        transport.reply = OtpResponse(ErrorCode.RESEND_TOO_SOON)
        expect(ErrorCode.RESEND_TOO_SOON) { gateway.resend(email, OtpPurpose.VERIFY_EMAIL) }
    }

    @Test fun notConnectedTransportFailsWithNetwork() = runTest {
        val offline = RemoteOtpGateway(NotConnectedOtpTransport)
        expect(ErrorCode.NETWORK) { offline.send(email, OtpPurpose.VERIFY_EMAIL) }
    }

    @Test fun noLocalCodeOrCooldownOnRemote() = runTest {
        assertNull(gateway.peekCode(email, OtpPurpose.VERIFY_EMAIL))
        assertEquals(0L, gateway.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL))
    }

    @Test fun requestToStringHidesCodeAndNewPassword() {
        val text = OtpRequest(OtpAction.SET_NEW_PASSWORD, email, OtpPurpose.RESET_PASSWORD, code = "654321", fresh = freshValue).toString()
        assertFalse(text.contains("654321"))
        assertFalse(text.contains(freshValue))
    }
}
