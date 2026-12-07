package com.courtpulse.app.services

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * مزامنة FCM Token مع بيانات المستخدم الحالي في Firestore (users/{uid}.fcmToken).
 *
 * API عامة لأبو عرب:
 * - استدعِ [syncCurrentToken] فورًا بعد نجاح تسجيل الدخول (Login / OTP Success).
 * - [FCMService.onNewToken] يستدعي [onTokenRefreshed] تلقائيًا عند تغيّر التوكن من Firebase،
 *   لا حاجة لاستدعائها يدويًا.
 *
 * لا تُخزَّن أي قيمة لمستخدم غير مسجل الدخول (currentUser == null) في كل الحالات.
 * نستخدم set(merge) بدل update() حتى لا تفشل العملية لو مستند المستخدم لم يُنشأ بعد
 * بكل حقوله (مثلاً بين نجاح Auth وإنشاء وثيقة users الكاملة من جهة أبو عرب).
 */
@Singleton
class FcmTokenSync @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging
) {

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_FCM_TOKEN = "fcmToken"
    }

    /** يجلب التوكن الحالي من FCM ويحفظه لدى المستخدم الحالي فقط. يتجاهل الطلب بأمان بدون استثناء لو فشل. */
    suspend fun syncCurrentToken() {
        val uid = auth.currentUser?.uid ?: return
        val token = try {
            messaging.token.await()
        } catch (e: Exception) {
            return
        }
        updateTokenForUser(uid, token)
    }

    /** تُستدعى من [FCMService.onNewToken] عند تغيّر التوكن تلقائيًا. */
    suspend fun onTokenRefreshed(newToken: String) {
        val uid = auth.currentUser?.uid ?: return
        updateTokenForUser(uid, newToken)
    }

    private suspend fun updateTokenForUser(uid: String, token: String) {
        firestore.collection(USERS_COLLECTION).document(uid)
            .set(mapOf(FIELD_FCM_TOKEN to token), SetOptions.merge())
            .await()
    }
}
