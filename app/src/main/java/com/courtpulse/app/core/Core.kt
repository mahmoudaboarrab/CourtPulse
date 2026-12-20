package com.courtpulse.app.core

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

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

/** One DataStore file: language, terms flag, and the encrypted login token (see data/remote/TokenStore). */
val Context.cpDataStore: DataStore<Preferences> by preferencesDataStore(name = "courtpulse_prefs")

/** The only preferences the app keeps on the device. Everything else comes from the backend. */
data class AppSettings(
    val language: AppLanguage = AppLanguage.AR,
    val termsAccepted: Boolean = false,
)

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val ds get() = context.cpDataStore

    val settings: Flow<AppSettings> = ds.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setLanguage(l: AppLanguage) = ds.edit { it[K_LANG] = l.tag }

    suspend fun setTermsAccepted(v: Boolean) = ds.edit { it[K_TERMS] = v }

    companion object {
        private val K_LANG = stringPreferencesKey("language")
        private val K_TERMS = booleanPreferencesKey("terms_accepted")

        private fun Preferences.toSettings() = AppSettings(
            language = AppLanguage.from(this[K_LANG]),
            termsAccepted = this[K_TERMS] ?: false,
        )

        /** Used from Activity.attachBaseContext, before Hilt injection. Tiny file → fast. */
        fun readLanguageBlocking(context: Context): AppLanguage = runBlocking {
            AppLanguage.from(context.applicationContext.cpDataStore.data.first()[K_LANG])
        }
    }
}

/** App time source (epoch ms). Injected so screens and tests don't call System.currentTimeMillis directly. */
interface AppClock {
    fun now(): Long
}

@Singleton
class SystemAppClock @Inject constructor() : AppClock {
    override fun now(): Long = System.currentTimeMillis()
}

/**
 * Everything that can go wrong, as a code the UI turns into an Arabic/English message (ErrorCode.messageRes in Common.kt).
 * The server-side codes are produced by data/remote/ApiErrors from HTTP statuses and replies.
 */
enum class ErrorCode {
    // ── Network / server ──
    /** No connection, DNS failure or timeout. */
    NETWORK,
    SERVER_ERROR,
    /** The server answered 2xx with a body the app can't read. */
    UNEXPECTED_RESPONSE,
    UNKNOWN,
    /** 401 on a request that carried a token: the session ended. */
    UNAUTHORIZED,
    NOT_SIGNED_IN,
    ACCOUNT_DISABLED,
    /** 403: the account's role can't use this route. */
    FORBIDDEN,
    NOT_FOUND,
    /** 422 with a message that has no dedicated code. */
    VALIDATION,
    TOO_MANY_REQUESTS,
    INVALID_STATE,

    // ── Booking ──
    SLOT_TAKEN,
    SLOT_CLOSED,
    SLOT_PAST,
    /** 429: too many unpaid bookings at once. */
    TOO_MANY_PENDING,
    BOOKING_CANNOT_BE_CANCELLED,
    BOOKING_ALREADY_STARTED,

    // ── Owner / courts ──
    /** A court with upcoming bookings can't be deleted. */
    COURT_HAS_UPCOMING_BOOKINGS,
    /** A court keeps 3 to 5 photos. */
    PHOTOS_LIMIT,
    /** The request body was too big (the host rejects large uploads). */
    PHOTO_TOO_LARGE,
    /** The maps link has no coordinates the app can read. */
    INVALID_MAPS_LINK,

    // ── Auth (mobile number + password) ──
    /** Not a valid Egyptian mobile (010/011/012/015 + 8 digits). */
    INVALID_PHONE,
    PHONE_ALREADY_EXISTS,
    WEAK_PASSWORD,
    PASSWORDS_DONT_MATCH,
    INVALID_CREDENTIALS,
    NAME_REQUIRED,
}

/** [detail] = the raw server message (English), kept only for debugging; never shown to the user. */
class CpException(val code: ErrorCode, val detail: String? = null) : Exception(code.name)
