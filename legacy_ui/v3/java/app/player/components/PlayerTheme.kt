package com.courtpulse.app.player.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.courtpulse.app.ui.theme.CourtPulseTheme

/**
 * Wrapper خاص بـ Player Module فوق CourtPulseTheme المشترك (بدون أي تعديل على ui/theme).
 *
 * - يفرض RTL افتراضيًا (التصميم: lang="ar" dir="rtl")، مع إمكانية LTR عند اختيار English.
 * - ألوان إضافية من Design System (surface-container-lowest/low/highest, on-warning) غير موجودة
 *   في Color.kt المشترك، فاتعرّفت هنا محليًا بدل تعديل الملف المشترك.
 *
 * ملاحظة: خط Cairo و Source Code Pro غير مضافين للمشروع (لا يوجد res/font). مستخدم حاليًا
 * الخط الافتراضي + FontFamily.Monospace للأكواد والأوقات.
 * TODO(Design): إضافة Cairo لـ res/font وربطه في Type.kt المشترك بعد اتفاق الفريق.
 */
object PlayerColors {
    val SurfaceLowest = Color(0xFF070A0E)
    val SurfaceLow = Color(0xFF10161D)
    val SurfaceHighest = Color(0xFF273240)
    val Warning = Color(0xFFFFB300)
    val OnWarning = Color(0xFF0B0F14)
    val PrimarySoft = Color(0x2600E676) // primary بشفافية ~15% للخلفيات الهادئة
    val ErrorSoft = Color(0x26FF5252)
    val WarningSoft = Color(0x26FFB300)
    val WhatsApp = Color(0xFF25D366)
}

object PlayerTextStyles {
    /** mono-lg: أكواد الحجز و OTP. */
    val MonoLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 2.sp
    )

    /** mono-sm: الأوقات والأسعار الرقمية. */
    val MonoSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
}

@Composable
fun PlayerTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    CourtPulseTheme {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                content()
            }
        }
    }
}
