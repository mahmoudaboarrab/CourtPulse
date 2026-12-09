package com.courtpulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CourtPulseTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OwnerNavHost()
                }
            }
        }
    }
}
