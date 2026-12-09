package com.courtpulse.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.courtpulse.app.services.NotificationHelper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.courtpulse.app.owner.navigation.OwnerNavHost
import com.courtpulse.app.ui.theme.CourtPulseTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * نقطة الدخول الرئيسية. تعرض حاليًا فقط Owner Module عبر OwnerNavHost
 * (لا يوجد منطق اختيار Owner/Player أو تسجيل دخول هنا بعد — خارج نطاق Navigation الحالية).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Android 13+: من غير طلب POST_NOTIFICATIONS وقت التشغيل، تذكيرات الحجز وإشعارات FCM مش هتظهر خالص.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* NotificationHelper بيفحص قبل كل عرض */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            CourtPulseTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OwnerNavHost()
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
