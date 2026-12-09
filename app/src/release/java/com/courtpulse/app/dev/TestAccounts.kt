package com.courtpulse.app.dev

/**
 * نسخة RELEASE من حسابات الاختبار: مقفولة تمامًا.
 * نفس الـ API بتاع app/src/debug عشان الكود المشترك يعمل compile، لكن مفيش أي bypass للـ OTP
 * ولا أي إيميلات أو باسوردات تجريبية جوه الـ Production APK.
 */
object TestAccounts {

    const val ENABLED = false
    const val PLAYER_EMAIL = ""
    const val OWNER_EMAIL = ""
    const val DEFAULT_PASSWORD = ""

    enum class Role { PLAYER, OWNER }

    @Suppress("UNUSED_PARAMETER")
    fun isTestAccount(email: String): Boolean = false

    @Suppress("UNUSED_PARAMETER", "RedundantSuspendModifier")
    suspend fun signIn(email: String, password: String): Role =
        throw UnsupportedOperationException("Test accounts are disabled in release builds")
}
