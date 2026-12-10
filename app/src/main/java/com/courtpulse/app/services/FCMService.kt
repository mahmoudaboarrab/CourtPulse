package com.courtpulse.app.services

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * خدمة Firebase Cloud Messaging. مسجّلة مسبقًا في AndroidManifest.xml
 * (android:name=".services.FCMService" — كانت معرّفة بالفعل قبل إنشاء هذا الملف).
 *
 * - Foreground: يصل أي Message يحتوي "data" إلى [onMessageReceived] حتى والتطبيق مفتوح،
 *   ونعرض الإشعار يدويًا عبر [NotificationHelper].
 * - Background: نفس الشيء لو الرسالة تحتوي data (أو data + notification)، أما رسائل
 *   notification-only فيعرضها النظام تلقائيًا بدون استدعاء onMessageReceived.
 * - Android 13+: صلاحية POST_NOTIFICATIONS تُفحص داخل [NotificationHelper.showNotification]
 *   قبل أي عرض فعلي؛ عدم منحها لا يسبب Crash، فقط لا يظهر الإشعار.
 *
 * التكامل مع Player Module: أبو عرب يقدر يمرّر "channelId" و/أو "notificationId" ضمن
 * data payload لو احتاج قناة أو معرف إشعار مختلف؛ القناة العامة (general_notifications)
 * تُستخدم افتراضيًا، أما تذكيرات الحجز نفسها فتأتي محليًا من [ReminderWorker] لا من FCM.
 */
@AndroidEntryPoint
class FCMService : FirebaseMessagingService() {

    @Inject
    lateinit var tokenSync: FcmTokenSync

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            tokenSync.onTokenRefreshed(token)
        }
    }

    // إصلاح: الـ scope ماكانش بيتلغى مع الـ Service (تسريب Coroutines).
    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title ?: message.data["title"] ?: "CourtPulse"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val channelId = message.data["channelId"] ?: NotificationHelper.CHANNEL_GENERAL
        val notificationId = message.data["notificationId"]?.toIntOrNull()
            ?: System.currentTimeMillis().toInt()

        NotificationHelper.showNotification(
            context = applicationContext,
            channelId = channelId,
            notificationId = notificationId,
            title = title,
            body = body
        )
    }
}
