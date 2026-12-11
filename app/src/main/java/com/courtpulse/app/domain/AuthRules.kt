package com.courtpulse.app.domain

import com.courtpulse.app.core.ErrorCode

/** What the sign-up screen sends to [AuthRepository.signUp]. No mobile number: it is not part of sign-up. */
data class SignUpForm(
    val fullName: String,
    val email: String,
    val typed: String,
    val again: String,
)

/** Why a one-time code was e-mailed. */
enum class OtpPurpose { VERIFY_EMAIL, RESET_PASSWORD }

/** Password requirements, also shown as a live checklist in the UI. */
enum class PasswordRule { MIN_LENGTH, UPPERCASE, LOWERCASE, DIGIT }

/** Pure validation rules shared by the UI (instant feedback) and the repository (source of truth). */
object AuthRules {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_NAME_LENGTH = 60

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())

    fun missingPasswordRules(typed: String): Set<PasswordRule> = buildSet {
        if (typed.length < MIN_PASSWORD_LENGTH) add(PasswordRule.MIN_LENGTH)
        if (typed.none { it in 'A'..'Z' }) add(PasswordRule.UPPERCASE)
        if (typed.none { it in 'a'..'z' }) add(PasswordRule.LOWERCASE)
        if (typed.none { it in '0'..'9' }) add(PasswordRule.DIGIT)
    }

    fun isStrongPassword(typed: String): Boolean = missingPasswordRules(typed).isEmpty()

    /** New password + its confirmation (sign-up and reset). */
    fun checkNewPassword(typed: String, confirm: String): ErrorCode? = when {
        !isStrongPassword(typed) -> ErrorCode.WEAK_PASSWORD
        typed != confirm -> ErrorCode.PASSWORDS_DONT_MATCH
        else -> null
    }

    /** First failing rule, in the order the fields appear on the screen. */
    fun validateSignUp(form: SignUpForm): ErrorCode? = when {
        form.fullName.isBlank() -> ErrorCode.NAME_REQUIRED
        !isValidEmail(form.email) -> ErrorCode.INVALID_EMAIL_FORMAT
        else -> checkNewPassword(form.typed, form.again)
    }
}
