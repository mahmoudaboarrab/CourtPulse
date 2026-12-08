package com.courtpulse.app.player.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerInfoRow
import com.courtpulse.app.player.components.PlayerOutlinedButton
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerTextStyles
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.formatEgp

/** كود تجريبي ثابت — بنفس صيغة CodeGenerator (6 أحرف بدون O/0/I/1). */
private const val MOCK_BOOKING_CODE = "K7M2QX"

/**
 * شاشة Player 7 من 11: تم تأكيد الحجز (التصميم: 7._booking_success.html).
 * onCopyCode / onShareWhatsApp بيتنفذوا من الـ NavHost (Clipboard / WhatsAppShare) عشان الشاشة تفضل UI بحتة.
 * TODO(Backend): استخدام الكود الحقيقي الراجع من CodeGenerator.generateUniqueBookingCode بدل MOCK_BOOKING_CODE.
 */
@Composable
fun PlayerBookingSuccessScreen(
    fieldId: String,
    dayId: String,
    slotIds: List<String>,
    onCopyCode: (code: String) -> Unit,
    onShareWhatsApp: (message: String) -> Unit,
    onBackToHome: () -> Unit,
    bookingCode: String = MOCK_BOOKING_CODE
) {
    val field = remember(fieldId) { MockPlayerData.field(fieldId) }
    val day = remember(dayId) { MockPlayerData.day(dayId) }
    val slots = remember(dayId, slotIds) {
        MockPlayerData.slotsFor(dayId).filter { it.id in slotIds }.sortedBy { it.startTime }
    }
    val timeRange = if (slots.isEmpty()) "—" else "${slots.first().startTime} – ${slots.last().endTime}"
    val total = slots.size.coerceAtLeast(1) * field.pricePerHour
    var copied by rememberSaveable { mutableStateOf(false) }

    val shareMessage = buildString {
        appendLine("تم حجز ملعب على CourtPulse ⚽")
        appendLine("الملعب: ${field.name}")
        appendLine("الموعد: ${day.dayName} ${day.dayNumber} ${day.monthName} • $timeRange")
        appendLine("الموقع: ${field.area}، القاهرة")
        appendLine("كود الحجز: $bookingCode")
        append("الإجمالي (كاش): ${formatEgp(total)}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 24.dp)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(PlayerColors.PrimarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PlayerIcons.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
            }
            Text(
                text = "تم تأكيد الحجز بنجاح!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "استخدم كود الحجز التالي عند الوصول للملعب والدفع كاش.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            val codeShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(codeShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), codeShape)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "كود الحجز الخاص بك",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = bookingCode,
                    style = PlayerTextStyles.MonoLarge.copy(fontSize = 32.sp, letterSpacing = 6.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = {
                    onCopyCode(bookingCode)
                    copied = true
                }) {
                    Icon(
                        imageVector = if (copied) PlayerIcons.Check else PlayerIcons.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (copied) "  تم النسخ" else "  نسخ الكود",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            PlayerCard {
                PlayerInfoRow(label = "الملعب", value = field.name)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlayerInfoRow(label = "اليوم", value = "${day.dayName} ${day.dayNumber} ${day.monthName}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlayerInfoRow(label = "الموعد", value = timeRange)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlayerInfoRow(label = "الموقع", value = "${field.area}، القاهرة")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PlayerInfoRow(
                    label = "الإجمالي (كاش)",
                    value = formatEgp(total),
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerPrimaryButton(
                text = "ابعت على واتساب",
                onClick = { onShareWhatsApp(shareMessage) },
                icon = PlayerIcons.Chat,
                containerColor = PlayerColors.WhatsApp,
                contentColor = PlayerColors.OnWarning
            )
            PlayerOutlinedButton(text = "العودة للرئيسية", onClick = onBackToHome, icon = PlayerIcons.Home)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerBookingSuccessScreenPreview() {
    PlayerTheme {
        PlayerBookingSuccessScreen(
            fieldId = "field_arena_alpha",
            dayId = "2026-12-08",
            slotIds = listOf("2026-12-08_21:00"),
            onCopyCode = {},
            onShareWhatsApp = {},
            onBackToHome = {}
        )
    }
}
