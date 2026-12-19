package com.courtpulse.app.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.courtpulse.app.core.cpDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the Sanctum Bearer token, the only piece of data the app keeps about the session.
 *
 * - Persisted in DataStore **encrypted** (AES-256/GCM, key lives in the Android Keystore, never leaves it).
 * - "Remember me" off → the token is kept in memory only, so closing the app ends the session.
 * - [current] is synchronous because OkHttp interceptors can't suspend; it reads an in-memory copy
 *   that is filled once at start-up (tiny file, same approach as SettingsStore.readLanguageBlocking).
 * - A decryption failure (e.g. Keystore reset) is treated as "signed out", never as a crash.
 */
@Singleton
class TokenStore @Inject constructor(@ApplicationContext private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var token: String? = runBlocking { readPersisted() }

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the server answered 401 on a request that carried a token. */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    fun current(): String? = token

    suspend fun save(newToken: String, remember: Boolean) {
        token = newToken
        context.cpDataStore.edit { prefs ->
            if (remember) prefs[KEY_TOKEN] = encrypt(newToken) else prefs.remove(KEY_TOKEN)
        }
    }

    suspend fun clear() {
        token = null
        context.cpDataStore.edit { it.remove(KEY_TOKEN) }
    }

    /** Called from the network layer (non-suspending) when the server rejects the token. */
    fun invalidate() {
        if (token == null) return
        token = null
        scope.launch { clear() }
        _sessionExpired.tryEmit(Unit)
    }

    // ───────────────────────── persistence ─────────────────────────

    private suspend fun readPersisted(): String? {
        val stored = context.cpDataStore.data.first()[KEY_TOKEN] ?: return null
        return decrypt(stored)
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        // iv (12 bytes) is random per encryption: store it in front of the ciphertext.
        return Base64.encodeToString(cipher.iv + body, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String? = try {
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        val iv = raw.copyOfRange(0, IV_BYTES)
        val body = raw.copyOfRange(IV_BYTES, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "courtpulse_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        val KEY_TOKEN = stringPreferencesKey("token_enc")
    }
}