package com.courtpulse.app.core

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

val Context.cpDataStore: DataStore<Preferences> by preferencesDataStore(name = "courtpulse_prefs")

/**
 * The ONLY things the app keeps on the device: the language (here) and the encrypted login token
 * (see data/remote/TokenStore.kt). Everything else comes from the backend.
 */
data class AppSettings(
    val language: AppLanguage = AppLanguage.AR,
)

/** DataStore-backed language setting. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val ds get() = context.cpDataStore

    val settings: Flow<AppSettings> = ds.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setLanguage(l: AppLanguage) = ds.edit { it[K_LANG] = l.tag }

    companion object {
        private val K_LANG = stringPreferencesKey("language")

        private fun Preferences.toSettings() = AppSettings(
            language = AppLanguage.from(this[K_LANG]),
        )

        /** Used from Activity.attachBaseContext, before Hilt injection. Tiny file → fast. */
        fun readLanguageBlocking(context: Context): AppLanguage = runBlocking {
            AppLanguage.from(context.applicationContext.cpDataStore.data.first()[K_LANG])
        }
    }
}

/** App time source (real device time). An interface so tests can freeze it. */
interface AppClock {
    fun now(): Long
}

@Singleton
class SystemAppClock @Inject constructor() : AppClock {
    override fun now(): Long = System.currentTimeMillis()
}

/**
 * Every failure the UI can show. Each code maps to one clear Arabic/English message
 * (strings.xml, see ui/common/Common.kt) and the network layer (data/remote/ApiErrors.kt)
 * produces them from the HTTP status / backend body.
 */
enum class ErrorCode {
    // ── Transport / HTTP status ──
    /** No internet, DNS failure, timeout. */
    NETWORK,
    /** 401: missing / expired token (or wrong credentials on login: see [INVALID_CREDENTIALS]). */
    UNAUTHORIZED,
    /** 403: wrong role or disabled account. */
    FORBIDDEN,
    /** 404 */
    NOT_FOUND,
    /** 409: the action conflicts with the current state (generic). */
    CONFLICT,
    /** 422: the server rejected the input (field messages in [CpException.fieldErrors]). */
    VALIDATION,
    /** 429: too many requests / too many unpaid bookings. */
    TOO_MANY_REQUESTS,
    /** 5xx */
    SERVER,
    UNKNOWN,

    // ── Auth ──
    NOT_SIGNED_IN,
    INVALID_CREDENTIALS,
    ACCOUNT_DISABLED,
    NAME_REQUIRED,
    INVALID_PHONE,
    PHONE_ALREADY_EXISTS,
    WEAK_PASSWORD,
    PASSWORDS_DONT_MATCH,
    ROLE_REQUIRED,

    // ── Booking ──
    /** 409 on POST bookings: somebody took the slot, the slot is closed, or it is in the past. */
    SLOT_TAKEN,
    /** 409 on cancel: already cancelled / expired / started. */
    CANNOT_CANCEL,

    // ── Owner courts ──
    /** A court keeps 3 to 5 photos. */
    PHOTOS_LIMIT,
    /** Court created but a photo upload failed: the court is NOT created again, retry only the photos. */
    PHOTO_UPLOAD_FAILED,
    /** Close time later than 23:00 or not after the open time. */
    INVALID_WORKING_HOURS,
    INVALID_PRICE,
}

/**
 * [serverMessage]: the backend's own `message` (English, for logs only, never shown to the user).
 * [fieldErrors]: the backend's `errors` map on 422, e.g. {"phone": ["has already been taken"]}.
 */
class CpException(
    val code: ErrorCode,
    val serverMessage: String? = null,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    cause: Throwable? = null,
) : Exception(serverMessage ?: code.name, cause)
