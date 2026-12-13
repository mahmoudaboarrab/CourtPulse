package com.courtpulse.app.core

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

enum class AppLanguage(val tag: String) {
    AR("ar"), EN("en");

    /** Latin-digit locale: the HTML shows Western digits (21:00, 250 ج.م) even in Arabic. */
    val locale: Locale get() = Locale.forLanguageTag(if (this == AR) "ar-EG-u-nu-latn" else "en")

    fun toggled() = if (this == AR) EN else AR

    companion object {
        fun from(tag: String?) = entries.firstOrNull { it.tag == tag } ?: AR
    }
}

fun Context.withLanguage(language: AppLanguage): Context {
    val config = Configuration(resources.configuration)
    config.setLocale(language.locale)
    config.setLayoutDirection(language.locale)
    return createConfigurationContext(config)
}

val Context.cpDataStore: DataStore<Preferences> by preferencesDataStore(name = "courtpulse_prefs")

data class AppSettings(
    val userId: String? = null,
    val language: AppLanguage = AppLanguage.AR,
    val termsAccepted: Boolean = false,
    val clockOffsetMs: Long = 0,
    val simulateNetworkError: Boolean = false,
    /** "تذكرني": false = the session ends when the app is closed. */
    val rememberMe: Boolean = true,
)

/** DataStore-backed session / language / terms flag / Dev Tools switches. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val ds get() = context.cpDataStore

    val settings: Flow<AppSettings> = ds.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setUser(id: String?) = ds.edit { if (id == null) it.remove(K_USER) else it[K_USER] = id }
    suspend fun setSession(id: String, rememberMe: Boolean) = ds.edit {
        it[K_USER] = id
        it[K_REMEMBER] = rememberMe
    }
    suspend fun setLanguage(l: AppLanguage) = ds.edit { it[K_LANG] = l.tag }
    suspend fun setTermsAccepted(v: Boolean) = ds.edit { it[K_TERMS] = v }
    suspend fun setClockOffset(v: Long) = ds.edit { it[K_CLOCK] = v }
    suspend fun setSimulateNetworkError(v: Boolean) = ds.edit { it[K_NET_ERR] = v }
    suspend fun clearAll() = ds.edit { prefs ->
        val lang = prefs[K_LANG]
        prefs.clear()
        if (lang != null) prefs[K_LANG] = lang
    }

    companion object {
        private val K_USER = stringPreferencesKey("user_id")
        private val K_LANG = stringPreferencesKey("language")
        private val K_TERMS = booleanPreferencesKey("terms_accepted")
        private val K_CLOCK = longPreferencesKey("clock_offset")
        private val K_NET_ERR = booleanPreferencesKey("simulate_network_error")
        private val K_REMEMBER = booleanPreferencesKey("remember_me")

        private fun Preferences.toSettings() = AppSettings(
            userId = this[K_USER],
            language = AppLanguage.from(this[K_LANG]),
            termsAccepted = this[K_TERMS] ?: false,
            clockOffsetMs = this[K_CLOCK] ?: 0L,
            simulateNetworkError = this[K_NET_ERR] ?: false,
            rememberMe = this[K_REMEMBER] ?: true,
        )

        /** Used from Activity.attachBaseContext, before Hilt injection. Tiny file → fast. */
        fun readLanguageBlocking(context: Context): AppLanguage = runBlocking {
            AppLanguage.from(context.applicationContext.cpDataStore.data.first()[K_LANG])
        }
    }
}

/** App time source. Dev Tools can fast-forward it to test reminders and the 10-min no-show rule. */
interface AppClock {
    fun now(): Long
    val offset: StateFlow<Long>
    suspend fun advanceBy(ms: Long)
    suspend fun setOffset(ms: Long)
}

@Singleton
class DevClock @Inject constructor(private val settings: SettingsStore) : AppClock {
    private val _offset = MutableStateFlow(runBlocking { settings.current().clockOffsetMs })
    override val offset: StateFlow<Long> = _offset.asStateFlow()
    override fun now(): Long = System.currentTimeMillis() + _offset.value
    override suspend fun advanceBy(ms: Long) = setOffset(_offset.value + ms)
    override suspend fun setOffset(ms: Long) {
        _offset.value = ms
        settings.setClockOffset(ms)
    }
}

enum class ErrorCode {
    NETWORK, SLOT_TAKEN, SLOT_CLOSED, SLOT_PAST,
    BANNED, NO_SHOW_TOO_EARLY, BOOKED_SLOT_LOCKED, PAST_SLOT_LOCKED, ALREADY_RATED, NOT_ATTENDED,
    IM_HERE_TOO_EARLY, INVALID_STATE, VALIDATION, NOT_FOUND, NOT_SIGNED_IN,
    /** A court-owner account tried a player-only action (each account has exactly one role). */
    OWNER_ACCOUNT,
    /** Not a valid Egyptian mobile (010/011/012/015 + 8 digits). */
    INVALID_PHONE,
    /** Registering a court needs a mobile on the account (the court number mirrors it). */
    PHONE_MISSING_FOR_VENUE,
    /** A suspended account tried to add a court (becoming an owner never lifts a ban). */
    BANNED_CANNOT_ADD_COURT,
    /** The first court would cancel the account's upcoming player bookings: the user must confirm first. */
    CONFIRM_CANCEL_PLAYER_BOOKINGS,
    /** A court keeps 3 to 5 photos. */
    PHOTOS_LIMIT,
    /** A court with CONFIRMED bookings that have not ended yet can't be deleted. */
    COURT_HAS_UPCOMING_BOOKINGS,

    // ── Auth (e-mail + password + e-mail OTP) ──
    INVALID_EMAIL_FORMAT,
    EMAIL_ALREADY_EXISTS,
    WEAK_PASSWORD,
    PASSWORDS_DONT_MATCH,
    INVALID_CREDENTIALS,
    EMAIL_NOT_VERIFIED,
    INVALID_OTP,
    OTP_EXPIRED,
    TOO_MANY_OTP_ATTEMPTS,
    RESEND_TOO_SOON,
    NAME_REQUIRED,
}

class CpException(val code: ErrorCode) : Exception(code.name)

/** Simulates network latency (300–800 ms) and, via Dev Tools, failures. */
@Singleton
class FakeNetwork @Inject constructor(private val settings: SettingsStore) {
    /** Tests turn this off. */
    var latencyEnabled: Boolean = true

    suspend fun call() {
        if (latencyEnabled) delay(Random.nextLong(300, 801))
        if (settings.current().simulateNetworkError) throw CpException(ErrorCode.NETWORK)
    }
}

/** 6 random digits; loops until [exists] says the code is free. Must run inside the booking transaction. */
class BookingCodeGenerator(private val random: Random = Random.Default) {
    suspend fun generate(exists: suspend (String) -> Boolean): String {
        while (true) {
            val code = random.nextInt(0, 1_000_000).toString().padStart(6, '0')
            if (!exists(code)) return code
        }
    }
}
