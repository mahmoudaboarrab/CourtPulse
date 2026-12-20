package com.courtpulse.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.SettingsRepository
import com.courtpulse.app.domain.User
import com.courtpulse.app.notifications.InAppNotice
import com.courtpulse.app.notifications.Notifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * [ready] = the saved session (if any) has been checked against the server, so the first screen is known.
 * [bootError] = that check failed (offline / server down): the root shows a retry button instead of the app.
 */
data class AppState(
    val settings: AppSettings,
    val user: User?,
    val now: Long,
    val ready: Boolean,
    val bootError: ErrorCode?,
)

private data class Boot(val ready: Boolean, val error: ErrorCode?)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val auth: AuthRepository,
    clock: AppClock,
    notifier: Notifier,
) : ViewModel() {
    private val boot = MutableStateFlow(Boot(ready = false, error = null))

    /** Local notification also shown as an in-app banner. */
    val notices: SharedFlow<InAppNotice> = notifier.events

    val state: StateFlow<AppState?> = combine(
        settingsRepo.settings, auth.currentUser, nowTicker(clock), boot,
    ) { s, u, now, b -> AppState(s, u, now, b.ready, b.error) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        restoreSession()
    }

    /** App start (and the retry button): GET auth/me with the saved token. No token = straight to sign-in. */
    fun restoreSession() {
        boot.value = Boot(ready = false, error = null)
        viewModelScope.launch {
            boot.value = try {
                auth.restoreSession()
                Boot(ready = true, error = null)
            } catch (e: CpException) {
                Boot(ready = false, error = e.code)
            }
        }
    }

    fun toggleLanguage() {
        val current = state.value?.settings?.language ?: AppLanguage.AR
        setLanguage(current.toggled())
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun acceptTerms() {
        viewModelScope.launch { settingsRepo.acceptTerms() }
    }

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }
}

/** Emits the current time now and every 30 s (booking cards and "starts soon" labels follow it). */
private fun nowTicker(clock: AppClock): Flow<Long> = flow {
    while (true) {
        emit(clock.now())
        delay(30_000)
    }
}
