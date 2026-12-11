package com.courtpulse.app.data.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    private val sample = "Test@1234"

    @Test fun hashVerifiesTheSameSecret() {
        val stored = PasswordHasher.hash(sample)
        assertTrue(stored.startsWith("pbkdf2$"))
        assertTrue(PasswordHasher.verify(sample, stored))
    }

    @Test fun wrongSecretIsRejected() {
        val stored = PasswordHasher.hash(sample)
        assertFalse(PasswordHasher.verify("Test@12345", stored))
        assertFalse(PasswordHasher.verify("test@1234", stored))
    }

    @Test fun saltMakesEveryHashDifferent() {
        val a = PasswordHasher.hash(sample)
        val b = PasswordHasher.hash(sample)
        assertNotEquals(a, b)
        assertTrue(PasswordHasher.verify(sample, a) && PasswordHasher.verify(sample, b))
    }

    @Test fun missingOrMalformedHashNeverMatches() {
        assertFalse(PasswordHasher.verify(sample, null))
        assertFalse(PasswordHasher.verify(sample, ""))
        assertFalse(PasswordHasher.verify(sample, "plain-text"))
        assertFalse(PasswordHasher.verify(sample, "pbkdf2\$abc\$!!\$!!"))
    }
}
