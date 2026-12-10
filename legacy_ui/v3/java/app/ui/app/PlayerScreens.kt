package com.courtpulse.app.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.ui.components.RemoteImage
import com.courtpulse.app.util.DateTimeUtils

@Composable
fun PlayerHome(vm: AppViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    AppScaffold(
        vm,
        title = if (tab == 0) "الملاعب المتاحة" else "حجوزاتي",
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.Home, null) },
                    label = { Text("الملاعب") },
                    modifier = Modifier.testTag("tab_courts")
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.CalendarMonth, null) },
                    label = { Text("حجوزاتي") },
                    modifier = Modifier.testTag("tab_bookings")
                )
            }
        }
    ) {
        if (tab == 0) CourtsList(vm) else MyBookings(vm)
    }
}

@Composable
private fun CourtsList(vm: AppViewModel) {
    val fields by remember { vm.backend.observeApprovedFields() }.collectAsState(initial = emptyList())
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("${fields.size} ملعب معتمد", color = Muted) }
        items(fields, key = { it.id }) { f -> FieldCard(f) { vm.open(Screen.Court(f.id)) } }
    }
}

@Composable
fun FieldCard(f: Field, badge: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("field_${f.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        RemoteImage(
            url = f.images.firstOrNull(),
            contentDescription = f.name,
            modifier = Modifier.fillMaxWidth().height(90.dp)
        ) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                badge?.invoke()
            }
            Text(f.address, style = MaterialTheme.typography.bodySmall, color = Muted)
            Text(
                "${Labels.money(f.pricePerHour)} / ساعة • ${f.format} • ${f.workingHoursStart}-${f.workingHoursEnd}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourtScreen(vm: AppViewModel, fieldId: String) {
    var field by remember { mutableStateOf<Field?>(null) }
    LaunchedEffect(fieldId) { field = runCatching { vm.backend.getField(fieldId) }.getOrNull() }
    val dates = remember { nextSevenDays() }
    var date by rememberSaveable { mutableStateOf(DateTimeUtils.formatDate(dates.first())) }
    val slots by remember(fieldId, date) { vm.backend.observeSlots(fieldId, date) }.collectAsState(initial = emptyList())
    var selected by remember(date) { mutableStateOf(setOf<String>()) }
    var booked by remember { mutableStateOf<Booking?>(null) }

    // لو موعد مختار اتحجز/اتقفل، يتشال من الاختيار.
    LaunchedEffect(slots) {
        selected = selected.filter { id -> slots.any { it.id == id && it.status == SlotStatus.OPEN } }.toSet()
    }

    AppScaffold(
        vm,
        title = field?.name ?: "الملعب",
        onBack = { vm.back() },
        bottomBar = {
            if (selected.isNotEmpty()) {
                val hours = slots.filter { it.id in selected }.sumOf { DateTimeUtils.hoursBetween(it.startTime, it.endTime) }
                val total = (field?.pricePerHour ?: 0.0) * hours
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${Labels.hours(hours)} ساعة × ${Labels.money(field?.pricePerHour ?: 0.0)}", color = Muted)
                            Text(
                                Labels.money(total),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("total_price")
                            )
                        }
                        Button(
                            onClick = {
                                vm.book(fieldId, date, selected.toList()) { b ->
                                    booked = b
                                    selected = emptySet()
                                }
                            },
                            enabled = !vm.busy,
                            modifier = Modifier.testTag("book")
                        ) { Text("احجز") }
                    }
                }
            }
        }
    ) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            field?.let { f ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(f.address, color = Muted)
                        Text("${f.format} • ${f.surfaceType}", color = Muted)
                        Text("${Labels.money(f.pricePerHour)} / ساعة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { DateChips(dates, date) { date = it } }
            item { Text("اختار ساعة أو أكتر متتالية:", style = MaterialTheme.typography.labelLarge) }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.forEach { s ->
                        SlotChip(s, selected = s.id in selected) {
                            val past = runCatching { DateTimeUtils.isInPast(s.date, s.startTime) }.getOrDefault(false)
                            when {
                                s.status == SlotStatus.BOOKED -> vm.showMessage("الموعد ${s.startTime} محجوز بالفعل، مينفعش يتحجز")
                                past -> vm.showMessage("الموعد ${s.startTime} وقته عدّى، مينفعش يتحجز")
                                s.status != SlotStatus.OPEN -> vm.showMessage("الموعد ${s.startTime} مقفول من المالك")
                                else -> {
                                    vm.clearMessage()
                                    selected = if (s.id in selected) selected - s.id else selected + s.id
                                }
                            }
                        }
                    }
                }
            }
            if (slots.isEmpty()) item { EmptyText("مفيش مواعيد في اليوم ده") }
        }
    }

    booked?.let { b ->
        AlertDialog(
            onDismissRequest = { booked = null },
            confirmButton = { TextButton(onClick = { booked = null }, modifier = Modifier.testTag("success_ok")) { Text("تمام") } },
            title = { Text("تم الحجز ✓") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("كود الحجز", color = Muted)
                    Text(
                        b.bookingCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = 3.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("booking_code")
                    )
                    Text("${b.fieldName}\n${b.date} • ${b.startTime} - ${b.endTime}")
                    Text("المبلغ: ${Labels.money(b.amount)} (كاش في الملعب)", fontWeight = FontWeight.Bold)
                    Text("هيوصلك تذكير قبل الموعد بساعة.", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun SlotChip(s: Slot, selected: Boolean, onClick: () -> Unit) {
    val past = runCatching { DateTimeUtils.isInPast(s.date, s.startTime) }.getOrDefault(false)
    val (label, color) = when {
        s.status == SlotStatus.BOOKED -> "محجوز" to ErrRed
        past -> "فات" to Muted
        s.status == SlotStatus.CLOSED -> "مقفول" to Muted
        selected -> "مختار" to MaterialTheme.colorScheme.onPrimary
        else -> "متاح" to OkGreen
    }
    val bg = when {
        selected -> MaterialTheme.colorScheme.primary
        s.status == SlotStatus.BOOKED -> ErrRed.copy(alpha = 0.12f)
        past || s.status == SlotStatus.CLOSED -> Color.Transparent
        else -> OkGreen.copy(alpha = 0.10f)
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .width(84.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else color.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag("slot_${s.startTime}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            s.startTime,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun MyBookings(vm: AppViewModel) {
    val list by remember { vm.backend.observeMyBookings() }.collectAsState(initial = emptyList())
    val me by vm.me.collectAsState()
    var disputeFor by remember { mutableStateOf<Booking?>(null) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                "عدد مرات الغياب المسجلة عليك: ${me?.noShowCount ?: 0}",
                color = WarnAmber,
                modifier = Modifier.testTag("noshow_count")
            )
        }
        if (list.isEmpty()) item { EmptyText("مفيش حجوزات لسه") }
        items(list, key = { it.id }) { b ->
            BookingCard(b, showPlayer = false) {
                if (b.canCancel()) {
                    OutlinedButton(onClick = { vm.cancelBooking(b) }, enabled = !vm.busy, modifier = Modifier.testTag("cancel_${b.id}")) {
                        Text("إلغاء الحجز")
                    }
                }
                if (b.canDispute()) {
                    OutlinedButton(onClick = { disputeFor = b }, enabled = !vm.busy, modifier = Modifier.testTag("dispute_${b.id}")) {
                        Text("فتح نزاع")
                    }
                }
            }
        }
    }

    disputeFor?.let { b ->
        var reason by remember(b.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { disputeFor = null },
            title = { Text("فتح نزاع على ${b.bookingCode}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("السبب") },
                    modifier = Modifier.fillMaxWidth().testTag("dispute_reason")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.openDispute(b.id, reason); disputeFor = null },
                    modifier = Modifier.testTag("dispute_submit")
                ) { Text("إرسال") }
            },
            dismissButton = { TextButton(onClick = { disputeFor = null }) { Text("رجوع") } }
        )
    }
}
