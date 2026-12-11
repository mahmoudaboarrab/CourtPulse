package com.courtpulse.app.data.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PBKDF2-HMAC-SHA256 with a random 16-byte salt. Stored as `pbkdf2$<iterations>$<salt b64>$<hash b64>`.
 * Passwords are never stored in clear text, even in the fake backend.
 */
object PasswordHasher {
    private const val PREFIX = "pbkdf2"
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    private val random = SecureRandom()
    private val encoder = Base64.getEncoder()
    private val decoder = Base64.getDecoder()

    fun hash(typed: String): String {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val derived = derive(typed, salt, ITERATIONS)
        return listOf(PREFIX, ITERATIONS.toString(), encoder.encodeToString(salt), encoder.encodeToString(derived)).joinToString("$")
    }

    /** Constant-time check. A null / malformed hash (e.g. Google-only account) never matches. */
    fun verify(typed: String, stored: String?): Boolean {
        val parts = stored?.split('$') ?: return false
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
        val salt = runCatching { decoder.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { decoder.decode(parts[3]) }.getOrNull() ?: return false
        return MessageDigest.isEqual(expected, derive(typed, salt, iterations))
    }

    private fun derive(typed: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(typed.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
