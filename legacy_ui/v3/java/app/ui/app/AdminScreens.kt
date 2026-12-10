package com.courtpulse.app.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.FieldStatus
import com.courtpulse.app.player.components.PlayerIcons

@Composable
fun AdminHome(vm: AppViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    AppScaffold(
        vm,
        title = if (tab == 0) "مراجعة الملاعب" else "النزاعات",
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.SportsSoccer, null) },
                    label = { Text("الملاعب") },
                    modifier = Modifier.testTag("tab_admin_courts")
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1; vm.clearMessage() },
                    icon = { Icon(PlayerIcons.Warning, null) },
                    label = { Text("النزاعات") },
                    modifier = Modifier.testTag("tab_disputes")
                )
            }
        }
    ) {
        if (tab == 0) AdminFields(vm) else AdminDisputes(vm)
    }
}

@Composable
private fun AdminFields(vm: AppViewModel) {
    val fields by remember { vm.backend.observeAllFields() }.collectAsState(initial = emptyList())
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("${fields.count { it.status == FieldStatus.PENDING }} ملعب مستني المراجعة", color = Muted) }
        items(fields, key = { it.id }) { f ->
            Card(
                Modifier.fillMaxWidth().testTag("admin_field_${f.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusBadge(Labels.fieldStatus(f.status), fieldStatusColor(f.status))
                    }
                    Text("${f.address} • ${Labels.money(f.pricePerHour)} / ساعة", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text("المالك: ${f.ownerId}", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (f.status == FieldStatus.PENDING) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.approveField(f.id) }, enabled = !vm.busy, modifier = Modifier.testTag("approve_${f.id}")) {
                                Text("موافقة")
                            }
                            OutlinedButton(onClick = { vm.rejectField(f.id) }, enabled = !vm.busy, modifier = Modifier.testTag("reject_${f.id}")) {
                                Text("رفض")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDisputes(vm: AppViewModel) {
    val list by remember { vm.backend.observeDisputes() }.collectAsState(initial = emptyList())
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("${list.count { it.status == BookingStatus.DISPUTED }} نزاع مفتوح", color = Muted) }
        if (list.isEmpty()) item { EmptyText("مفيش نزاعات") }
        items(list, key = { it.id }) { b ->
            BookingCard(b, showPlayer = true) {
                if (b.status == BookingStatus.DISPUTED) {
                    Button(onClick = { vm.resolveDispute(b.id, true) }, enabled = !vm.busy, modifier = Modifier.testTag("favor_player_${b.id}")) {
                        Text("لصالح اللاعب")
                    }
                    OutlinedButton(onClick = { vm.resolveDispute(b.id, false) }, enabled = !vm.busy, modifier = Modifier.testTag("favor_owner_${b.id}")) {
                        Text("لصالح المالك")
                    }
                }
            }
        }
    }
}
