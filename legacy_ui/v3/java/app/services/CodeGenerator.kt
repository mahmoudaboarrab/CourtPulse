package com.courtpulse.app.services

import java.security.SecureRandom

/**
 * كود الحجز: 6 حروف/أرقام عشوائية (من غير الحروف اللي بتتلخبط زي O/0 و I/1).
 * generate → check unique. على السيرفر (Laravel) لازم كمان Unique Index على booking_code.
 */
object CodeGenerator {
    private val random = SecureRandom()
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 6

    fun randomCode(): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    fun uniqueCode(existing: Set<String>): String {
        repeat(10_000) {
            val code = randomCode()
            if (code !in existing) return code
        }
        error("تعذر توليد كود فريد")
    }
}
