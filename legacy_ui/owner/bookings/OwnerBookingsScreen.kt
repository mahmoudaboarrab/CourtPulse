@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.bookings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.owner.common.OwnerEmptyState
import com.courtpulse.app.owner.common.OwnerErrorState
import com.courtpulse.app.owner.common.OwnerFormField
import com.courtpulse.app.owner.common.OwnerLoadingIndicator
import com.courtpulse.app.owner.common.UiState

/**
 * شاشة: Owner Bookings (3 من 6 شاشات Owner). المسار المقترح: owner/bookings/
 *
 * منطق كامل: بحث بكود الحجز، فلترة حسب الحالة، تأكيد الدفع، تسجيل حضور/غياب سريع،
 * وعرض سبب/حل الاعتراض عند وجوده. التصميم الحالي مؤقت بـ Material3 الافتراضي فقط —
 * سيُستبدل بتصميم Stitch عند استلام الصور (لا تُعتبر هذه الواجهة نهائية).
 */
@Composable
fun OwnerBookingsScreen(
    onOpenDispute: (bookingId: String) -> Unit,
    viewModel: OwnerBookingsViewModel = hiltViewModel()
) {
    val listState by viewModel.listState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("حجوزات ملاعبي") }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OwnerFormField(
                value = filter.searchCode,
                label = "بحث بكود الحجز",
                onValueChange = { value -> viewModel.updateFilter { it.copy(searchCode = value) } }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusFilterChip("الكل", null, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = null) } }
                StatusFilterChip("مؤكد", BookingStatus.CONFIRMED, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = BookingStatus.CONFIRMED) } }
                StatusFilterChip("مكتمل", BookingStatus.COMPLETED, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = BookingStatus.COMPLETED) } }
                StatusFilterChip("غياب", BookingStatus.NO_SHOW, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = BookingStatus.NO_SHOW) } }
                StatusFilterChip("نزاع", BookingStatus.DISPUTED, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = BookingStatus.DISPUTED) } }
                StatusFilterChip("ملغي", BookingStatus.CANCELLED, filter.statusFilter) { viewModel.updateFilter { f -> f.copy(statusFilter = BookingStatus.CANCELLED) } }
            }

            if (actionState is UiState.Error) {
                Text(
                    text = (actionState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            when (val current = listState) {
                is UiState.Loading -> OwnerLoadingIndicator()
                is UiState.Error -> OwnerErrorState(message = current.message)
                is UiState.Empty -> OwnerEmptyState(message = "لا توجد حجوزات مطابقة")
                is UiState.Success -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(current.data, key = { it.id }) { booking ->
                            BookingCard(
                                booking = booking,
                                onConfirmPayment = { viewModel.confirmPayment(booking.id) },
                                onMarkCompleted = { viewModel.markCompleted(booking.id) },
                                onMarkArrived = { viewModel.markPlayerArrived(booking.id) },
                                onMarkNoShow = { viewModel.markNoShow(booking.id, booking.playerId) },
                                onOpenDispute = { onOpenDispute(booking.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    value: String?,
    current: String?,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label + if (current == value) " ✓" else "") }
    )
}

@Composable
private fun BookingCard(
    booking: Booking,
    onConfirmPayment: () -> Unit,
    onMarkCompleted: () -> Unit,
    onMarkArrived: () -> Unit,
    onMarkNoShow: () -> Unit,
    onOpenDispute: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("كود الحجز: ${booking.bookingCode}", style = MaterialTheme.typography.titleSmall)
            Text("اللاعب: ${booking.playerName}")
            Text("${booking.date} • ${booking.startTime} - ${booking.endTime}")
            Text("المبلغ: %.2f".format(booking.amount))
            Text("الحالة: ${bookingStatusLabel(booking.status)}")
            if (booking.playerArrived) Text("اللاعب حضر ✓")
            Text("الدفع: " + if (booking.paymentConfirmed) "مؤكد" else "غير مؤكد")
            if (booking.status == BookingStatus.DISPUTED) {
                Text(
                    "اعتراض: ${booking.disputeReason.orEmpty()}",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!booking.paymentConfirmed && booking.status != BookingStatus.CANCELLED) {
                    TextButton(onClick = onConfirmPayment) { Text("تأكيد الدفع") }
                }
                if (booking.status == BookingStatus.CONFIRMED) {
                    if (!booking.playerArrived) {
                        TextButton(onClick = onMarkArrived) { Text("حضر اللاعب") }
                        TextButton(onClick = onMarkNoShow) { Text("لم يحضر") }
                    }
                    TextButton(onClick = onMarkCompleted) { Text("اكتمل") }
                }
                if (booking.status == BookingStatus.DISPUTED) {
                    Button(onClick = onOpenDispute) { Text("مراجعة النزاع") }
                }
            }
        }
    }
}

private fun bookingStatusLabel(status: String): String = when (status) {
    BookingStatus.CONFIRMED -> "مؤكد"
    BookingStatus.COMPLETED -> "مكتمل"
    BookingStatus.NO_SHOW -> "غياب"
    BookingStatus.DISPUTED -> "نزاع"
    BookingStatus.CANCELLED -> "ملغي"
    else -> status
}
