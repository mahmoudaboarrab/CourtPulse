package com.courtpulse.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import com.courtpulse.app.data.fake.DatabaseSeeder
import com.courtpulse.app.data.fake.nowTicker
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.NotificationRepository
import com.courtpulse.app.domain.SettingsRepository
import com.courtpulse.app.domain.User
import com.courtpulse.app.notifications.InAppNotice
import com.courtpulse.app.notifications.Notifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppState(
    val settings: AppSettings,
    val user: User?,
    val now: Long,
    val seeded: Boolean,
) {
    val banned: Boolean get() = user != null && !user.isOwner && user.isBanned(now)
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val auth: AuthRepository,
    private val notifications: NotificationRepository,
    seeder: DatabaseSeeder,
    clock: AppClock,
    notifier: Notifier,
) : ViewModel() {
    private val seeded = MutableStateFlow(false)

    /** Local "push" also shown as an in-app banner. */
    val notices: SharedFlow<InAppNotice> = notifier.events

    val state: StateFlow<AppState?> = combine(
        settingsRepo.settings, auth.currentUser, nowTicker(clock), seeded,
    ) { s, u, now, ready -> AppState(s, u, now, ready) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Bootstrap only: the fake DB must be seeded before the first screen reads it.
        viewModelScope.launch {
            seeder.ensureSeeded()
            // "تذكرني" off: the previous session ends when the app starts again.
            auth.applyRememberMe()
            seeded.value = true
        }
        // Deliver notifications queued for this user while another user was active on the device.
        viewModelScope.launch {
            settingsRepo.settings.map { it.userId }.distinctUntilChanged().collect { id ->
                if (id != null) runCatching { notifications.flushQueued(id) }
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
