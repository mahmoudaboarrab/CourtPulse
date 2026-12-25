package com.courtpulse.app.data

import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.domain.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Language and "terms accepted": the only preferences kept on the device (DataStore). */
@Singleton
class LocalSettingsRepository @Inject constructor(
    private val store: SettingsStore,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = store.settings

    override suspend fun setLanguage(language: AppLanguage) {
        store.setLanguage(language)
    }

    override suspend fun acceptTerms() {
        store.setTermsAccepted(true)
    }
}
