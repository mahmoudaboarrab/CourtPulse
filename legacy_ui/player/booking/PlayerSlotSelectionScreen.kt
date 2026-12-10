package com.courtpulse.app.player.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerSectionTitle
import com.courtpulse.app.player.components.PlayerTextStyles
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerDayUi
import com.courtpulse.app.player.model.PlayerSlotUi
import com.courtpulse.app.player.model.PlayerFieldUi
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.Flow
import com.courtpulse.app.player.model.formatEgp

private const val SLOTS_PER_ROW = 3

/**
 * شاشة Player 6 من 11: اختيار الموعد وتأكيد الحجز (التصميم: 6.html).
 * اختيار يوم + ساعة أو أكتر (الإجمالي بيتحسب محليًا). المواعيد المقفولة (محجوزة) مش قابلة للاختيار.
 * TODO(Backend): جلب Slots من Firestore (status = open فقط قابلة للحجز) وإنشاء Booking داخل Transaction
 * يحدّث Slot.status = booked، ثم توليد الكود عبر CodeGenerator.generateUniqueBookingCode.
 */
@Composable
fun PlayerSlotSelectionScreen(
    field: PlayerFieldUi,
    slotsFor: (dayId: String) -> Flow<List<PlayerSlotUi>>,
    onBack: () -> Unit,
    onConfirmBooking: (dayId: String, slotIds: List<String>) -> Unit,
    isSubmitting: Boolean = false
) {
    var selectedDayId by rememberSaveable { mutableStateOf(MockPlayerData.days.first().id) }
    var selectedSlotIds by rememberSaveable { mutableStateOf(listOf<String>()) }

    val day = MockPlayerData.day(selectedDayId)
    val slotsFlow = remember(field.id, selectedDayId) { slotsFor(selectedDayId) }
    val slots by slotsFlow.collectAsState(initial = emptyList())
    // لو موعد اتحجز من حد تاني وهو مختار، بيتشال من الاختيار تلقائي.
    val selectedSlots = slots.filter { it.id in selectedSlotIds && it.isAvailable }.sortedBy { it.startTime }
    val total = selectedSlots.size * field.pricePerHour

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(title = "اختيار الموعد وتأكيد الحجز", subtitle = field.name, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlayerSectionTitle(text = "اختر اليوم")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MockPlayerData.days.forEach { item ->
                    DayChip(
                        day = item,
                        selected = item.id == selectedDayId,
                        onClick = {
                            if (item.id != selectedDayId) {
                                selectedDayId = item.id
                                selectedSlotIds = emptyList()
                            }
                        }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerSectionTitle(text = "المواعيد المتاحة", modifier = Modifier.weight(1f))
                Text(
                    text = "مدة الساعة: 60 دقيقة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slots.chunked(SLOTS_PER_ROW).forEach { rowSlots ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowSlots.forEach { slot ->
                            SlotCell(
                                slot = slot,
                                selected = slot.id in selectedSlotIds,
                                onClick = {
                                    selectedSlotIds = if (slot.id in selectedSlotIds) {
                                        selectedSlotIds - slot.id
                                    } else {
                                        selectedSlotIds + slot.id
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(SLOTS_PER_ROW - rowSlots.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            PlayerCard {
                Text(text = field.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${day.dayName} ${day.dayNumber} ${day.monthName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (selectedSlots.isEmpty()) "لسه ما اخترتش موعد"
                    else selectedSlots.joinToString("  ،  ") { "${it.startTime} – ${it.endTime}" },
                    style = PlayerTextStyles.MonoSmall,
                    color = if (selectedSlots.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PlayerIcons.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "الدفع كاش في الملعب",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = formatEgp(total),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        PlayerPrimaryButton(
            text = if (isSubmitting) "جاري الحجز..." else "تأكيد الحجز",
            onClick = { onConfirmBooking(selectedDayId, selectedSlots.map { it.id }) },
            enabled = selectedSlots.isNotEmpty() && !isSubmitting,
            modifier = Modifier
                .background(PlayerColors.SurfaceLow)
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }
}

@Composable
private fun DayChip(day: PlayerDayUi, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = day.dayName, style = MaterialTheme.typography.labelMedium, color = content)
        Text(
            text = day.dayNumber,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}

@Composable
private fun SlotCell(
    slot: PlayerSlotUi,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        !slot.isAvailable -> PlayerColors.SurfaceLow
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val content = when {
        !slot.isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .clickable(enabled = slot.isAvailable, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!slot.isAvailable) {
            Icon(
                imageVector = PlayerIcons.Lock,
                contentDescription = "محجوز",
                tint = content,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = slot.startTime, style = PlayerTextStyles.MonoSmall, color = content)
    }
}

