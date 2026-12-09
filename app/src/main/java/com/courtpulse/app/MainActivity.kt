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
import com.courtpulse.app.player.navigation.PlayerNavHost
import com.courtpulse.app.ui.theme.CourtPulseTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * نقطة الدخول الرئيسية. بتبدأ بـ Player Module (Splash ← Login ← Terms ← Home) بـ Mock Data،
 * وOwner Module بيتفتح من البروفايل ("سجّل ملعبك"). TODO(Backend): تسجيل دخول حقيقي واختيار الدور.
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
                    PlayerNavHost()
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
