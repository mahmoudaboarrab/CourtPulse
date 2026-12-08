package com.courtpulse.app.player.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar

/**
 * شاشة Player 3 من 11: قواعد اللعب والحجز / الشروط وسياسة الإلغاء (التصميم: 3.html).
 * بتتعرض بعد تسجيل الدخول (showAccept = true) أو من البروفايل للقراءة فقط (showAccept = false).
 * TODO(Backend): حفظ موافقة اللاعب على الشروط لو الفريق قرر يضيف حقل لها في User.
 */
@Composable
fun PlayerTermsScreen(
    onBack: () -> Unit,
    onAccept: () -> Unit,
    showAccept: Boolean = true
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "قواعد اللعب والحجز",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "الشروط وسياسة الإلغاء",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "نلتزم بضمان مواعيد دقيقة للجميع. يرجى مراجعة قواعد الحضور والإلغاء قبل المتابعة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TermsRuleCard(
                icon = PlayerIcons.Schedule,
                title = "سياسة الإلغاء الصارمة",
                body = "إلغاء مجاني حتى 4 ساعات قبل الموعد، بعد كده يُحتسب No-show.",
                accent = MaterialTheme.colorScheme.primary
            )
            TermsRuleCard(
                icon = PlayerIcons.Warning,
                title = "قاعدة الـ 3 مخالفات (3-Strike Ban)",
                body = "تسجيل 3 حالات No-show يؤدي إلى حظر الحساب تلقائياً من الحجز لمدة 30 يوماً لضمان جدية المواعيد.",
                accent = MaterialTheme.colorScheme.error
            )
            TermsRuleCard(
                icon = PlayerIcons.CheckCircle,
                title = "الحضور قبل المباراة",
                body = "يرجى التواجد بالملعب قبل موعد الحجز بـ 10 دقائق على الأقل لتسجيل الدخول.",
                accent = MaterialTheme.colorScheme.primary
            )
        }
        if (showAccept) {
            PlayerPrimaryButton(
                text = "أوافق وأكمل",
                onClick = onAccept,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun TermsRuleCard(icon: ImageVector, title: String, body: String, accent: Color) {
    PlayerCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerTermsScreenPreview() {
    PlayerTheme {
        PlayerTermsScreen(onBack = {}, onAccept = {})
    }
}
