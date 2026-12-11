package com.courtpulse.app.domain

import com.courtpulse.app.core.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRulesTest {
    private val good = "Test@1234"

    @Test fun acceptsValidEmails() {
        listOf("player@test.com", "a.b+c@mail.example.eg", "  Owner@Test.com  ").forEach {
            assertTrue(it, AuthRules.isValidEmail(it))
        }
    }

    @Test fun rejectsInvalidEmails() {
        listOf("", "player", "player@", "@test.com", "player@test", "pla yer@test.com", "player@test.c").forEach {
            assertFalse(it, AuthRules.isValidEmail(it))
        }
    }

    @Test fun normalizeEmailTrimsAndLowercases() {
        assertEquals("owner@test.com", AuthRules.normalizeEmail("  Owner@TEST.com "))
    }

    @Test fun missingRulesListsEachFailedRequirement() {
        assertEquals(PasswordRule.entries.toSet(), AuthRules.missingPasswordRules(""))
        assertEquals(setOf(PasswordRule.MIN_LENGTH), AuthRules.missingPasswordRules("Ab1"))
        assertEquals(setOf(PasswordRule.UPPERCASE, PasswordRule.DIGIT), AuthRules.missingPasswordRules("abcdefgh"))
        assertTrue(AuthRules.missingPasswordRules(good).isEmpty())
        assertTrue(AuthRules.isStrongPassword(good))
    }

    @Test fun newPasswordChecksStrengthBeforeMatch() {
        assertEquals(ErrorCode.WEAK_PASSWORD, AuthRules.checkNewPassword("weak", "other"))
        assertEquals(ErrorCode.PASSWORDS_DONT_MATCH, AuthRules.checkNewPassword(good, "Test@12345"))
        assertNull(AuthRules.checkNewPassword(good, good))
    }

    @Test fun signUpReportsTheFirstInvalidField() {
        assertEquals(ErrorCode.NAME_REQUIRED, AuthRules.validateSignUp(SignUpForm(" ", "bad", "x", "y")))
        assertEquals(ErrorCode.INVALID_EMAIL_FORMAT, AuthRules.validateSignUp(SignUpForm("Ahmed", "bad", good, good)))
        assertEquals(ErrorCode.WEAK_PASSWORD, AuthRules.validateSignUp(SignUpForm("Ahmed", "a@b.com", "abc", "abc")))
        assertEquals(ErrorCode.PASSWORDS_DONT_MATCH, AuthRules.validateSignUp(SignUpForm("Ahmed", "a@b.com", good, "x")))
        assertNull(AuthRules.validateSignUp(SignUpForm("Ahmed", "a@b.com", good, good)))
    }
}
