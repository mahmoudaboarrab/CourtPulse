package com.courtpulse.app.services

import android.content.Context
import android.util.Log
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.data.repository.AuthRepository
import com.courtpulse.app.data.session.SessionManager
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * مزامنة FCM Token مع السيرفر (POST /auth/fcm-token).
 * - [syncCurrentToken] بعد نجاح تسجيل الدخول.
 * - [FCMService.onNewToken] بيستدعي [onTokenRefreshed].
 * - في وضع الـ Fake أو لو Firebase مش متهيأ (مفيش google-services.json): مفيش أي استدعاء لـ Firebase،
 *   وبيتبعت توكن وهمي للـ fake endpoint عشان المسار نفسه يتجرّب. مفيش Crash في أي حالة.
 */
@Singleton
class FcmTokenSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val session: SessionManager,
    private val auth: AuthRepository
) {

    fun isFirebaseReady(): Boolean = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    suspend fun syncCurrentToken() {
        val uid = session.currentUserId ?: return
        if (BuildConfig.USE_FAKE_BACKEND || !isFirebaseReady()) {
            Log.i(TAG, "FCM متخطّى (fake=${BuildConfig.USE_FAKE_BACKEND}, firebase=${isFirebaseReady()}) — توكن وهمي")
            send("fake-fcm-token-$uid")
            return
        }
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }
            .onFailure { Log.w(TAG, "تعذر جلب FCM token", it) }
            .getOrNull() ?: return
        send(token)
    }

    suspend fun onTokenRefreshed(newToken: String) {
        if (session.currentUserId == null) return
        send(newToken)
    }

    private suspend fun send(token: String) {
        runCatching { auth.registerFcmToken(token) }.onFailure { Log.w(TAG, "فشل تسجيل FCM token", it) }
    }

    private companion object {
        const val TAG = "FcmTokenSync"
    }
}
