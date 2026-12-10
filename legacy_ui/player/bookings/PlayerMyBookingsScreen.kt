package com.courtpulse.app.player.bookings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerBottomBar
import com.courtpulse.app.player.components.PlayerCard
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerEmptyState
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerOutlinedButton
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerStatusBadge
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTextStyles
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerBookingStatus
import com.courtpulse.app.player.model.PlayerBookingUi
import com.courtpulse.app.player.model.formatEgp

/**
 * شاشة Player 8 من 11: حجوزاتي — الحالية / السابقة (التصميم: 8._my_bookings.html).
 * "أنا موجود" و"أنا كنت موجود" (اعتراض No-show) بيتسجلوا محليًا بس.
 * TODO(Backend): جلب Bookings الخاصة بـ playerId من Firestore، وتسجيل الاعتراض بتحويل
 * Booking.status إلى disputed مع disputeReason (حسب العقد المشترك).
 */
@Composable
fun PlayerMyBookingsScreen(
    ratedBookingIds: Set<String>,
    onRateBooking: (bookingId: String) -> Unit,
    onOpenMaps: (fieldId: String) -> Unit,
    onShareWhatsApp: (message: String) -> Unit,
    onTabSelected: (PlayerTab) -> Unit,
    bookings: List<PlayerBookingUi> = MockPlayerData.bookings,
    onCancelBooking: (bookingId: String) -> Unit = {},
    onOpenDispute: (bookingId: String, reason: String) -> Unit = { _, _ -> }
) {
    var showCurrent by rememberSaveable { mutableStateOf(true) }
    var arrivedIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var disputedIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var disputeTarget by rememberSaveable { mutableStateOf<String?>(null) }

    val current = bookings.filter { it.status == PlayerBookingStatus.Upcoming && !it.isPast }
    val past = bookings.filter { it !in current }
    val visible = if (showCurrent) current else past

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(
            title = "حجوزاتي",
            actions = {
                if (current.isNotEmpty()) {
                    PlayerStatusBadge(
                        text = "${current.size} حجز نشط",
                        contentColor = MaterialTheme.colorScheme.primary,
                        containerColor = PlayerColors.PrimarySoft,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
        )
        SegmentedTabs(
            showCurrent = showCurrent,
            onSelect = { showCurrent = it },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        if (visible.isEmpty()) {
            Box(modifier = Modifier.weight(1f)) {
                PlayerEmptyState(
                    icon = PlayerIcons.CalendarMonth,
                    title = if (showCurrent) "مفيش حجوزات حالية" else "مفيش حجوزات سابقة",
                    message = "احجز ملعبك من الرئيسية وهتلاقيه هنا."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visible, key = { it.id }) { booking ->
                    BookingCard(
                        booking = booking,
                        arrived = booking.id in arrivedIds,
                        disputed = booking.status == PlayerBookingStatus.Disputed,
                        rated = booking.isRated || booking.id in ratedBookingIds,
                        onArrived = { arrivedIds = arrivedIds + booking.id },
                        onShareWhatsApp = {
                            onShareWhatsApp(
                                "حجزي على CourtPulse ⚽\n${booking.fieldName} • ${booking.area}\n" +
                                    "${booking.dateLabel} • ${booking.timeRange}\nكود الحجز: ${booking.bookingCode}"
                            )
                        },
                        onOpenMaps = { onOpenMaps(booking.fieldId) },
                        onRate = { onRateBooking(booking.id) },
                        onDispute = { disputeTarget = booking.id },
                        onCancel = { onCancelBooking(booking.id) }
                    )
                }
            }
        }
        PlayerBottomBar(selected = PlayerTab.Bookings, onTabSelected = onTabSelected)
    }

    disputeTarget?.let { targetId ->
        AlertDialog(
            onDismissRequest = { disputeTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(text = "فتح نزاع على الحجز") },
            text = {
                Text(text = "هيتبعت اعتراضك «أنا كنت موجود» للأدمن يراجعه، ولو اتقبل هيتلغي التحذير.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onOpenDispute(targetId, "أنا كنت موجود في الملعب")
                    disputeTarget = null
                }) { Text(text = "إرسال الاعتراض", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { disputeTarget = null }) { Text(text = "إلغاء") }
            }
        )
    }
}

@Composable
private fun SegmentedTabs(showCurrent: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val outer = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outer)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp)
    ) {
        listOf(true to "الحالية", false to "السابقة").forEach { (isCurrent, label) ->
            val selected = isCurrent == showCurrent
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(isCurrent) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: PlayerBookingUi,
    arrived: Boolean,
    disputed: Boolean,
    rated: Boolean,
    onArrived: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onOpenMaps: () -> Unit,
    onRate: () -> Unit,
    onDispute: () -> Unit,
    onCancel: () -> Unit = {}
) {
    val isNoShow = booking.status == PlayerBookingStatus.NoShow
    PlayerCard(
        borderColor = if (isNoShow && !disputed) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.outlineVariant
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = booking.fieldName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            StatusBadge(status = booking.status, disputed = disputed)
        }
        Text(
            text = "${booking.dateLabel} • ${booking.timeRange}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (booking.status == PlayerBookingStatus.Upcoming) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${booking.area} • الدفع كاش في الملعب (${formatEgp(booking.amount)})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(text = booking.bookingCode, style = PlayerTextStyles.MonoSmall, color = MaterialTheme.colorScheme.primary)
            }
            PlayerPrimaryButton(
                text = if (arrived) "تم تسجيل وصولك" else "أنا موجود",
                onClick = onArrived,
                enabled = !arrived,
                icon = if (arrived) PlayerIcons.Check else PlayerIcons.CheckCircle
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerOutlinedButton(
                    text = "واتساب",
                    onClick = onShareWhatsApp,
                    icon = PlayerIcons.Chat,
                    contentColor = PlayerColors.WhatsApp,
                    modifier = Modifier.weight(1f)
                )
                PlayerOutlinedButton(
                    text = "Google Maps",
                    onClick = onOpenMaps,
                    icon = PlayerIcons.LocationOn,
                    modifier = Modifier.weight(1f)
                )
            }
            if (booking.canCancel) {
                PlayerOutlinedButton(
                    text = "إلغاء الحجز",
                    onClick = onCancel,
                    icon = PlayerIcons.Close,
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
        }
        if (booking.status == PlayerBookingStatus.Completed) {
            PlayerOutlinedButton(
                text = if (rated) "تم التقييم — شكرًا!" else "تقييم الملعب",
                onClick = onRate,
                enabled = !rated,
                icon = PlayerIcons.Star,
                contentColor = PlayerColors.Warning
            )
        }
        if (disputed) {
            Text(
                text = "اعتراضك اتبعت للأدمن وقيد المراجعة.",
                style = MaterialTheme.typography.bodySmall,
                color = PlayerColors.Warning
            )
        } else if (booking.canDispute) {
            PlayerOutlinedButton(
                text = if (isNoShow) "أنا كنت موجود" else "فتح نزاع",
                onClick = onDispute,
                icon = PlayerIcons.Warning,
                contentColor = MaterialTheme.colorScheme.error
            )
        }
        booking.disputeResolution?.let { resolution ->
            Text(
                text = "قرار الأدمن: $resolution",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusBadge(status: PlayerBookingStatus, disputed: Boolean) {
    when {
        status == PlayerBookingStatus.NoShow && disputed -> PlayerStatusBadge(
            text = PlayerBookingStatus.Disputed.label,
            contentColor = PlayerColors.Warning,
            containerColor = PlayerColors.WarningSoft
        )
        status == PlayerBookingStatus.Upcoming -> PlayerStatusBadge(
            text = status.label,
            contentColor = MaterialTheme.colorScheme.primary,
            containerColor = PlayerColors.PrimarySoft
        )
        status == PlayerBookingStatus.NoShow -> PlayerStatusBadge(
            text = status.label,
            contentColor = MaterialTheme.colorScheme.error,
            containerColor = PlayerColors.ErrorSoft
        )
        status == PlayerBookingStatus.Disputed -> PlayerStatusBadge(
            text = status.label,
            contentColor = PlayerColors.Warning,
            containerColor = PlayerColors.WarningSoft
        )
        else -> PlayerStatusBadge(text = status.label)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerMyBookingsScreenPreview() {
    PlayerTheme {
        PlayerMyBookingsScreen(
            ratedBookingIds = emptySet(),
            onRateBooking = {},
            onOpenMaps = {},
            onShareWhatsApp = {},
            onTabSelected = {}
        )
    }
}
