@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.courtpulse.app.owner.slots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.owner.common.OwnerEmptyState
import com.courtpulse.app.owner.common.OwnerErrorState
import com.courtpulse.app.owner.common.OwnerFormField
import com.courtpulse.app.owner.common.OwnerLoadingIndicator
import com.courtpulse.app.owner.common.UiState

/**
 * شاشة: Manage Slots (4 من 6 شاشات Owner). المسار المقترح: owner/slots/
 *
 * عرض Slots يوم معيّن لملعب معيّن، إنشاء Slot جديد بالساعة، فتح/إغلاق. منع التكرار
 * والتعارض مع Slot محجوز محمي بالكامل داخل SlotRepository (هذه الشاشة لا تكرر الحماية،
 * فقط تعرض رسالة الخطأ القادمة من هناك عبر actionState).
 * تصميم مؤقت بـ Material3 الافتراضي — ينتظر صور Stitch.
 *
 * onBack: زر الرجوع في TopAppBar فقط (أُضيف ضمن خطوة Navigation)، يُستدعى من NavHost
 * (navController.popBackStack())، لا علاقة له بمنطق الشاشة أو الـ ViewModel.
 */
@Composable
fun ManageSlotsScreen(
    fieldId: String,
    initialDate: String,
    onBack: () -> Unit,
    viewModel: ManageSlotsViewModel = hiltViewModel()
) {
    var date by remember { mutableStateOf(initialDate) }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }

    val slotsState by viewModel.slotsState.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    LaunchedEffect(fieldId, date) {
        viewModel.observe(fieldId, date)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إدارة المواعيد") },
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
                value = date,
                label = "التاريخ (yyyy-MM-dd)",
                onValueChange = { date = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OwnerFormField(
                    value = startTime,
                    label = "بداية الموعد (HH:mm)",
                    onValueChange = { startTime = it },
                    modifier = Modifier.weight(1f)
                )
                OwnerFormField(
                    value = endTime,
                    label = "نهاية الموعد (HH:mm أو 24:00)",
                    onValueChange = { endTime = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = { viewModel.createSlot(startTime, endTime) },
                enabled = actionState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("إنشاء موعد جديد")
            }

            if (actionState is UiState.Error) {
                Text(
                    text = (actionState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Text(
                "مواعيد اليوم",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )

            when (val current = slotsState) {
                is UiState.Loading -> OwnerLoadingIndicator()
                is UiState.Error -> OwnerErrorState(message = current.message)
                is UiState.Empty -> OwnerEmptyState(message = "لا توجد مواعيد لهذا اليوم")
                is UiState.Success -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(current.data, key = { it.id }) { slot ->
                            SlotRow(
                                slot = slot,
                                onOpen = { viewModel.openSlot(slot.id) },
                                onClose = { viewModel.closeSlot(slot.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotRow(slot: Slot, onOpen: () -> Unit, onClose: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("${slot.startTime} - ${slot.endTime}", style = MaterialTheme.typography.titleSmall)
                Text(statusLabel(slot.status))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when (slot.status) {
                    SlotStatus.OPEN -> TextButton(onClick = onClose) { Text("إغلاق") }
                    SlotStatus.CLOSED -> TextButton(onClick = onOpen) { Text("فتح") }
                    // SlotStatus.BOOKED: لا أزرار - الحماية من التعديل مفروضة أصلًا في SlotRepository.
                }
            }
        }
    }
}

private fun statusLabel(status: String): String = when (status) {
    SlotStatus.OPEN -> "مفتوح"
    SlotStatus.BOOKED -> "محجوز"
    SlotStatus.CLOSED -> "مغلق"
    else -> status
}
