package com.courtpulse.app.domain

import com.courtpulse.app.core.ErrorCode

/**
 * What the sign-up screen sends to [AuthRepository.signUp].
 * The account is identified by the mobile number (the backend has no e-mail login) and the role
 * (player or court owner) is chosen here once: it can't be changed later.
 */
data class SignUpForm(
    val fullName: String,
    val phone: String,
    val typed: String,
    val again: String,
    val role: UserRole,
)

/** Password requirement shown as a live checklist. The backend only requires 8 characters. */
enum class PasswordRule { MIN_LENGTH }

/** Pure validation rules shared by the UI (instant feedback) and the repository (checked before any request). */
object AuthRules {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_NAME_LENGTH = 60

    /** "01XXXXXXXXX" (what the backend accepts) or null when the text isn't a valid Egyptian mobile. */
    fun normalizePhone(phone: String): String? = normalizeEgyptianMobile(phone)

    fun isValidPhone(phone: String): Boolean = normalizePhone(phone) != null

    fun missingPasswordRules(typed: String): Set<PasswordRule> = buildSet {
        if (typed.length < MIN_PASSWORD_LENGTH) add(PasswordRule.MIN_LENGTH)
    }

    fun isStrongPassword(typed: String): Boolean = missingPasswordRules(typed).isEmpty()

    /** New password + its confirmation. */
    fun checkNewPassword(typed: String, confirm: String): ErrorCode? = when {
        !isStrongPassword(typed) -> ErrorCode.WEAK_PASSWORD
        typed != confirm -> ErrorCode.PASSWORDS_DONT_MATCH
        else -> null
    }

    /** First failing rule, in the order the fields appear on the screen. */
    fun validateSignUp(form: SignUpForm): ErrorCode? = when {
        form.fullName.isBlank() -> ErrorCode.NAME_REQUIRED
        !isValidPhone(form.phone) -> ErrorCode.INVALID_PHONE
        else -> checkNewPassword(form.typed, form.again)
    }

    /** Sign-in only checks the shape of the input: whether the password is right is the server's call. */
    fun validateSignIn(phone: String, typed: String): ErrorCode? = when {
        !isValidPhone(phone) -> ErrorCode.INVALID_PHONE
        typed.isEmpty() -> ErrorCode.INVALID_CREDENTIALS
        else -> null
    }
}