@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.courtpulse.app.ui.components.RemoteImage
import androidx.hilt.navigation.compose.hiltViewModel
import com.courtpulse.app.owner.common.OwnerEmptyState
import com.courtpulse.app.owner.common.OwnerErrorState
import com.courtpulse.app.owner.common.OwnerLoadingIndicator
import com.courtpulse.app.owner.common.UiState

/**
 * شاشة: Owner Dashboard (2 من 6 شاشات Owner). المسار المقترح: owner/dashboard/
 * عرض ملخص ملاعب وحجوزات المالك الحالي فقط (محصور بـ ownerId داخل ViewModel/Repository).
 */
@Composable
fun OwnerDashboardScreen(
    onNavigateToBookings: () -> Unit,
    onNavigateToSlots: (fieldId: String) -> Unit,
    onNavigateToEditField: (fieldId: String) -> Unit,
    onNavigateToRegistration: () -> Unit,
    viewModel: OwnerDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { androidx.compose.material3.Text("لوحة تحكم المالك") }) }) { padding ->
        when (val current = state) {
            is UiState.Loading -> OwnerLoadingIndicator(modifier = Modifier.padding(padding))
            is UiState.Error -> OwnerErrorState(message = current.message, modifier = Modifier.padding(padding))
            is UiState.Empty -> OwnerEmptyState(
                message = "لا توجد ملاعب مسجّلة بعد",
                modifier = Modifier.padding(padding)
            )
            is UiState.Success -> {
                val summary = current.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryCard("إجمالي الحجوزات", summary.totalBookings.toString())
                            SummaryCard("الحجوزات الحالية", summary.currentBookings.toString())
                            SummaryCard("الحجوزات المكتملة", summary.completedBookings.toString())
                            SummaryCard("الحجوزات الملغاة", summary.cancelledBookings.toString())
                            SummaryCard("الإيرادات", "%.2f".format(summary.totalRevenue))
                        }
                    }
                    // إصلاح: onNavigateToBookings و onNavigateToRegistration كانوا متمررين من الـ NavHost بس مفيش
                    // أي زرار بيناديهم — شاشة الحجوزات وتسجيل ملعب جديد كانوا مستحيل الوصول لهم من الداشبورد.
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.Button(
                                onClick = onNavigateToBookings,
                                modifier = Modifier.weight(1f)
                            ) { Text("الحجوزات") }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onNavigateToRegistration,
                                modifier = Modifier.weight(1f)
                            ) { Text("إضافة ملعب") }
                        }
                    }
                    item { Text("ملاعبي", style = MaterialTheme.typography.titleMedium) }
                    if (summary.fields.isEmpty()) {
                        item { Text("لا توجد ملاعب مسجّلة بعد", style = MaterialTheme.typography.bodyMedium) }
                    }
                    items(summary.fields, key = { it.id }) { field ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                RemoteImage(
                                    url = field.images.firstOrNull(),
                                    contentDescription = field.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    fallback = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("لا توجد صورة", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                )
                                Text(field.name, style = MaterialTheme.typography.titleSmall)
                                Text("الحالة: ${fieldStatusLabel(field.status)}")
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(onClick = { onNavigateToSlots(field.id) }) {
                                        Text("إدارة المواعيد")
                                    }
                                    TextButton(onClick = { onNavigateToEditField(field.id) }) {
                                        Text("تعديل")
                                    }
                                }
                            }
                        }
                    }
                    item { Text("الحجوزات القادمة", style = MaterialTheme.typography.titleMedium) }
                    if (summary.upcomingBookings.isEmpty()) {
                        item { Text("لا توجد حجوزات قادمة", style = MaterialTheme.typography.bodyMedium) }
                    }
                    items(summary.upcomingBookings, key = { it.id }) { booking ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${booking.date} - ${booking.startTime}")
                                Text("كود الحجز: ${booking.bookingCode}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

private fun fieldStatusLabel(status: String): String = when (status) {
    com.courtpulse.app.data.model.FieldStatus.PENDING -> "قيد المراجعة"
    com.courtpulse.app.data.model.FieldStatus.APPROVED -> "معتمد"
    com.courtpulse.app.data.model.FieldStatus.REJECTED -> "مرفوض"
    else -> status
}
