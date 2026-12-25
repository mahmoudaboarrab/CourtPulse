package com.courtpulse.app.domain

import com.courtpulse.app.core.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRulesTest {
    private val phone = "01012345678"
    private val good = "12345678"

    private fun form(name: String = "Ahmed", mobile: String = phone, typed: String = good, again: String = good) =
        SignUpForm(name, mobile, typed, again, UserRole.PLAYER)

    @Test fun normalizesPhoneToTheBackendFormat() {
        assertEquals(phone, AuthRules.normalizePhone("+20 101 234 5678"))
        assertTrue(AuthRules.isValidPhone(phone))
        assertFalse(AuthRules.isValidPhone("0221234567"))
        assertNull(AuthRules.normalizePhone("player@test.com"))
    }

    @Test fun passwordOnlyNeedsEightCharacters() {
        assertEquals(setOf(PasswordRule.MIN_LENGTH), AuthRules.missingPasswordRules("1234567"))
        assertTrue(AuthRules.missingPasswordRules(good).isEmpty())
        assertTrue(AuthRules.isStrongPassword("abcdefgh"))
    }

    @Test fun newPasswordChecksLengthBeforeMatch() {
        assertEquals(ErrorCode.WEAK_PASSWORD, AuthRules.checkNewPassword("short", "other"))
        assertEquals(ErrorCode.PASSWORDS_DONT_MATCH, AuthRules.checkNewPassword(good, "123456789"))
        assertNull(AuthRules.checkNewPassword(good, good))
    }

    @Test fun signUpReportsTheFirstInvalidField() {
        assertEquals(ErrorCode.NAME_REQUIRED, AuthRules.validateSignUp(form(name = " ", mobile = "bad")))
        assertEquals(ErrorCode.INVALID_PHONE, AuthRules.validateSignUp(form(mobile = "bad", typed = "x")))
        assertEquals(ErrorCode.WEAK_PASSWORD, AuthRules.validateSignUp(form(typed = "abc", again = "abc")))
        assertEquals(ErrorCode.PASSWORDS_DONT_MATCH, AuthRules.validateSignUp(form(again = "x")))
        assertNull(AuthRules.validateSignUp(form()))
    }

    @Test fun signInChecksOnlyTheShapeOfTheInput() {
        assertEquals(ErrorCode.INVALID_PHONE, AuthRules.validateSignIn("bad", good))
        assertEquals(ErrorCode.INVALID_CREDENTIALS, AuthRules.validateSignIn(phone, ""))
        assertNull(AuthRules.validateSignIn(phone, "1"))
    }
}
