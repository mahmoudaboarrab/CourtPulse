@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.noshow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.owner.common.OwnerConfirmDialog
import com.courtpulse.app.owner.common.OwnerErrorState
import com.courtpulse.app.owner.common.OwnerFormField
import com.courtpulse.app.owner.common.OwnerLoadingIndicator
import com.courtpulse.app.owner.common.UiState

/**
 * شاشة: No-show Flow (6 من 6 شاشات Owner). المسار المقترح: owner/noshow/
 *
 * بحث عن الحجز بكوده (محصور بملاعب المالك الحالي داخل Repository)، تسجيل عدم الحضور،
 * وعرض/حل الاعتراض (disputed) بإحدى الحالات النهائية المعتمدة فقط.
 * لا تعديل مباشر لـ noShowCount من هنا؛ التحديث محمي بالكامل داخل
 * OwnerBookingRepository.markNoShow (Transaction). تصميم مؤقت — ينتظر صور Stitch.
 *
 * onBack: زر الرجوع في TopAppBar فقط (أُضيف ضمن خطوة Navigation)، يُستدعى من NavHost
 * (navController.popBackStack()). الوصول لهذه الشاشة من OwnerBookingsScreen عبر
 * onOpenDispute لا يمرّر bookingId (Option A المعتمدة) — إدخال الكود يدوي كما كان.
 */
@Composable
fun NoShowScreen(
    onBack: () -> Unit,
    viewModel: NoShowViewModel = hiltViewModel()
) {
    var codeInput by remember { mutableStateOf("") }
    var showResolveDialog by remember { mutableStateOf(false) }
    var pendingResolution by remember { mutableStateOf<String?>(null) }
    var resolutionNote by remember { mutableStateOf("") }

    val bookingState by viewModel.bookingState.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تسجيل عدم الحضور / النزاعات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("‹", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OwnerFormField(
                value = codeInput,
                label = "كود الحجز",
                onValueChange = { codeInput = it }
            )
            Button(
                onClick = { viewModel.loadBookingByCode(codeInput.trim()) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text("بحث")
            }

            if (actionState is UiState.Error) {
                Text(
                    text = (actionState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            when (val current = bookingState) {
                is UiState.Loading -> OwnerLoadingIndicator()
                is UiState.Error -> OwnerErrorState(message = current.message)
                is UiState.Success -> {
                    val booking = current.data
                    Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("اللاعب: ${booking.playerName}")
                            Text("${booking.date} • ${booking.startTime} - ${booking.endTime}")
                            Text("الحالة: ${statusLabel(booking.status)}")

                            if (booking.status == BookingStatus.DISPUTED) {
                                Text(
                                    "سبب الاعتراض: ${booking.disputeReason.orEmpty()}",
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (booking.status == BookingStatus.CONFIRMED) {
                                    OutlinedButton(onClick = {
                                        viewModel.markNoShow(booking.id, booking.playerId)
                                    }) { Text("تسجيل عدم الحضور") }
                                }
                                if (booking.status == BookingStatus.DISPUTED) {
                                    // حل النزاع من الجهة المخولة فقط — الصلاحية الفعلية يجب أن
                                    // تُفرض في Firestore Rules، هذه الشاشة لا تتحقق من الهوية.
                                    OutlinedButton(onClick = {
                                        pendingResolution = BookingStatus.COMPLETED
                                        showResolveDialog = true
                                    }) { Text("حل: اكتمل") }
                                    OutlinedButton(onClick = {
                                        pendingResolution = BookingStatus.NO_SHOW
                                        showResolveDialog = true
                                    }) { Text("حل: غياب") }
                                    OutlinedButton(onClick = {
                                        pendingResolution = BookingStatus.CANCELLED
                                        showResolveDialog = true
                                    }) { Text("حل: إلغاء") }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    if (showResolveDialog && bookingState is UiState.Success) {
        val booking = (bookingState as UiState.Success<Booking>).data
        OwnerConfirmDialog(
            title = "تأكيد حل النزاع",
            message = "هل تريد تحديد نتيجة النزاع كـ \"${statusLabel(pendingResolution ?: "")}\"؟",
            onConfirm = {
                val resolution = pendingResolution
                if (resolution != null) {
                    viewModel.resolveDispute(booking.id, resolution, resolutionNote)
                }
                showResolveDialog = false
                pendingResolution = null
                resolutionNote = ""
            },
            onDismiss = {
                showResolveDialog = false
                pendingResolution = null
            }
        )
    }
}

private fun statusLabel(status: String): String = when (status) {
    BookingStatus.CONFIRMED -> "مؤكد"
    BookingStatus.COMPLETED -> "مكتمل"
    BookingStatus.NO_SHOW -> "غياب"
    BookingStatus.DISPUTED -> "نزاع"
    BookingStatus.CANCELLED -> "ملغي"
    else -> status
}
