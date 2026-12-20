package com.courtpulse.app.data.remote

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.AuthRules
import com.courtpulse.app.domain.ReminderScheduler
import com.courtpulse.app.domain.SignUpForm
import com.courtpulse.app.domain.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sign-up / sign-in against the Laravel API (phone + password, Sanctum token).
 * The only thing kept on the device is the encrypted token ([TokenStore]); the user is re-read from the server
 * (GET auth/me) every time the app starts.
 */
@Singleton
class RemoteAuthRepository @Inject constructor(
    private val api: ApiService,
    private val tokens: TokenStore,
    private val errors: ApiErrors,
    private val reminders: ReminderScheduler,
) : AuthRepository {

    private val _user = MutableStateFlow<User?>(null)
    override val currentUser: Flow<User?> = _user.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        // The server rejected the token (revoked / expired): the app falls back to the sign-in screen.
        scope.launch {
            tokens.sessionExpired.collect {
                reminders.cancelAll()
                _user.value = null
            }
        }
    }

    override suspend fun restoreSession(): User? {
        if (tokens.current() == null) {
            _user.value = null
            return null
        }
        return try {
            val user = errors.call { api.me().data?.toDomain() ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE) }
            _user.value = user
            user
        } catch (e: CpException) {
            when (e.code) {
                // The token is no longer valid, or belongs to an account the app can't serve (admin): start clean.
                ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.ACCOUNT_DISABLED -> {
                    tokens.clear()
                    reminders.cancelAll()
                    _user.value = null
                    null
                }
                // Offline / server down: keep the token, the caller shows a retry button.
                else -> throw e
            }
        }
    }

    override suspend fun signUp(form: SignUpForm): User {
        AuthRules.validateSignUp(form)?.let { throw CpException(it) }
        val phone = AuthRules.normalizePhone(form.phone) ?: throw CpException(ErrorCode.INVALID_PHONE)
        val data = errors.call {
            api.register(
                RegisterRequestDto(
                    name = form.fullName.trim().take(AuthRules.MAX_NAME_LENGTH),
                    phone = phone,
                    password = form.typed,
                    role = form.role.toApi(),
                ),
            ).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        }
        val user = data.user.toDomain()
        tokens.save(data.token, remember = true)
        _user.value = user
        return user
    }

    override suspend fun signIn(phone: String, password: String, rememberMe: Boolean): User {
        AuthRules.validateSignIn(phone, password)?.let { throw CpException(it) }
        val normalized = AuthRules.normalizePhone(phone) ?: throw CpException(ErrorCode.INVALID_PHONE)
        val data = errors.call {
            api.login(LoginRequestDto(phone = normalized, password = password)).data
                ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        }
        // Mapped before the token is saved: an admin account throws FORBIDDEN and must not stay signed in.
        val user = data.user.toDomain()
        tokens.save(data.token, remember = rememberMe)
        _user.value = user
        return user
    }

    override suspend fun logout() {
        // The session ends locally even when the server can't be reached.
        try {
            errors.call { api.logout() }
        } catch (_: CpException) {
        }
        reminders.cancelAll()
        tokens.clear()
        _user.value = null
    }
}
