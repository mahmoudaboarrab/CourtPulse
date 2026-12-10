package com.courtpulse.app.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.util.DateTimeUtils

@Composable
fun OwnerHome(vm: AppViewModel, uid: String) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    AppScaffold(
        vm,
        title = if (tab == 0) "ملاعبي" else "حجوزات ملاعبي",
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.SportsSoccer, null) },
                    label = { Text("ملاعبي") },
                    modifier = Modifier.testTag("tab_my_courts")
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.CalendarMonth, null) },
                    label = { Text("الحجوزات") },
                    modifier = Modifier.testTag("tab_owner_bookings")
                )
            }
        }
    ) {
        if (tab == 0) OwnerFields(vm, uid) else OwnerBookings(vm, uid)
    }
}

@Composable
private fun OwnerFields(vm: AppViewModel, uid: String) {
    val fields by remember(uid) { vm.backend.observeOwnerFields(uid) }.collectAsState(initial = emptyList())
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Button(onClick = { vm.open(Screen.RegisterCourt) }, modifier = Modifier.fillMaxWidth().testTag("register_court")) {
                Icon(PlayerIcons.Add, null)
                Text("  تسجيل ملعب جديد")
            }
        }
        if (fields.isEmpty()) item { EmptyText("مفيش ملاعب مسجلة") }
        items(fields, key = { it.id }) { f ->
            FieldCard(f, badge = { StatusBadge(Labels.fieldStatus(f.status), fieldStatusColor(f.status)) }) {
                vm.open(Screen.OwnerCourt(f.id))
            }
        }
    }
}

@Composable
private fun OwnerBookings(vm: AppViewModel, uid: String) {
    val list by remember(uid) { vm.backend.observeOwnerBookings(uid) }.collectAsState(initial = emptyList())
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("${list.size} حجز على ملاعبك", color = Muted) }
        items(list, key = { it.id }) { b ->
            BookingCard(b, showPlayer = true) {
                if (b.canMarkNoShow()) {
                    OutlinedButton(onClick = { vm.markNoShow(b) }, enabled = !vm.busy, modifier = Modifier.testTag("noshow_${b.id}")) {
                        Text("تسجيل غياب")
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterCourtScreen(vm: AppViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var format by rememberSaveable { mutableStateOf("5 ضد 5") }
    var price by rememberSaveable { mutableStateOf("") }
    var start by rememberSaveable { mutableStateOf("16:00") }
    var end by rememberSaveable { mutableStateOf("24:00") }
    val me by vm.me.collectAsState()

    AppScaffold(vm, title = "تسجيل ملعب جديد", onBack = { vm.back() }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("الملعب الجديد بيتسجل pending لحد ما الأدمن يوافق عليه.", color = Muted)
            Input(name, { name = it }, "اسم الملعب", "court_name")
            Input(address, { address = it }, "العنوان", "court_address")
            Input(area, { area = it }, "المنطقة", "court_area")
            Input(format, { format = it }, "النوع (مثلاً 5 ضد 5)", "court_format")
            Input(price, { price = it }, "سعر الساعة (ج.م)", "court_price", KeyboardType.Number)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Input(start, { start = it }, "بداية العمل", "court_start", modifier = Modifier.weight(1f))
                Input(end, { end = it }, "نهاية العمل", "court_end", modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    val p = price.trim().toDoubleOrNull()
                    when {
                        name.isBlank() -> vm.showMessage("اكتب اسم الملعب")
                        p == null || p <= 0 -> vm.showMessage("سعر الساعة لازم يكون رقم أكبر من صفر")
                        !DateTimeUtils.isValidTime(start, allowEndOfDay = false) || !DateTimeUtils.isValidTime(end) ->
                            vm.showMessage("ساعات العمل لازم تكون بصيغة HH:mm")
                        else -> vm.registerCourt(
                            Field(
                                name = name.trim(), address = address.trim(), area = area.trim(), format = format.trim(),
                                phone = me?.phone.orEmpty(), pricePerHour = p,
                                workingHoursStart = start.trim(), workingHoursEnd = end.trim()
                            )
                        )
                    }
                },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().testTag("submit_court")
            ) { Text("تسجيل الملعب") }
        }
    }
}

@Composable
fun OwnerCourtScreen(vm: AppViewModel, uid: String, fieldId: String) {
    val fields by remember(uid) { vm.backend.observeOwnerFields(uid) }.collectAsState(initial = emptyList())
    val field = fields.firstOrNull { it.id == fieldId }
    val dates = remember { nextSevenDays() }
    var date by rememberSaveable { mutableStateOf(DateTimeUtils.formatDate(dates.first())) }
    val slots by remember(fieldId, date) { vm.backend.observeSlots(fieldId, date) }.collectAsState(initial = emptyList())
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }

    AppScaffold(vm, title = field?.name ?: "الملعب", onBack = { vm.back() }) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            field?.let { f ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${Labels.money(f.pricePerHour)} / ساعة • ${f.workingHoursStart}-${f.workingHoursEnd}",
                            color = Muted,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(Labels.fieldStatus(f.status), fieldStatusColor(f.status))
                    }
                }
            }
            item { DateChips(dates, date) { date = it } }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إضافة موعد يوم $date", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Input(start, { start = it }, "من (18:00)", "slot_start", modifier = Modifier.weight(1f))
                            Input(end, { end = it }, "إلى (19:00)", "slot_end", modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = { vm.addSlot(fieldId, date, start, end) { start = ""; end = "" } },
                            enabled = !vm.busy,
                            modifier = Modifier.fillMaxWidth().testTag("add_slot")
                        ) { Text("إضافة موعد") }
                    }
                }
            }
            item { Text("${slots.size} موعد في اليوم ده", color = Muted) }
            items(slots, key = { it.id }) { s ->
                val past = runCatching { DateTimeUtils.isInPast(s.date, s.startTime) }.getOrDefault(false)
                Row(
                    Modifier.fillMaxWidth().testTag("owner_slot_${s.startTime}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s.startTime} - ${s.endTime}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    val (label, color) = when {
                        s.status == SlotStatus.BOOKED -> "محجوز" to ErrRed
                        past -> "فات" to Muted
                        s.status == SlotStatus.CLOSED -> "مقفول" to Muted
                        else -> "متاح" to OkGreen
                    }
                    StatusBadge(label, color)
                    if (!past && s.status != SlotStatus.BOOKED) {
                        OutlinedButton(onClick = { vm.toggleSlot(s) }, enabled = !vm.busy, modifier = Modifier.padding(start = 8.dp)) {
                            Text(if (s.status == SlotStatus.CLOSED) "فتح" else "قفل")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Input(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    tag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.testTag(tag)
    )
}
