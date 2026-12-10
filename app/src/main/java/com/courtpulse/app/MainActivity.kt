package com.courtpulse.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.courtpulse.app.services.NotificationHelper
import com.courtpulse.app.ui.app.AppRoot
import com.courtpulse.app.ui.app.AppViewModel
import com.courtpulse.app.ui.theme.CourtPulseTheme
import dagger.hilt.android.AndroidEntryPoint

/** نقطة الدخول: تسجيل دخول (OTP + اختيار الدور + دخول سريع تجريبي) ← شاشات اللاعب / المالك / الأدمن. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    // Android 13+: من غير POST_NOTIFICATIONS تذكيرات الحجز مش هتظهر (من غير crash).
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            CourtPulseTheme {
                AppRoot(vm)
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
