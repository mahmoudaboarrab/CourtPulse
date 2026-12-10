package com.courtpulse.app.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.FieldStatus

/** شاشة أدمن بسيطة جدًا (كفاية للاختبار): اعتماد/رفض الملاعب وحل النزاعات. */
@Composable
fun AdminScreen(
    onLogout: () -> Unit,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val fields by viewModel.fields.collectAsStateWithLifecycle()
    val disputes by viewModel.disputes.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "لوحة الأدمن",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onLogout) { Text("⇄ تبديل الحساب") }
            }
        }

        item { SectionTitle("الملاعب (${fields.size})") }
        items(fields, key = { "f_${it.id}" }) { field ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = field.name, fontWeight = FontWeight.Bold)
                    Text(
                        text = "الحالة: ${fieldStatusLabel(field.status)} • المالك: ${field.ownerId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (field.status != FieldStatus.APPROVED) {
                            Button(onClick = { viewModel.approve(field.id) }) { Text("اعتماد") }
                        }
                        if (field.status != FieldStatus.REJECTED) {
                            OutlinedButton(onClick = { viewModel.reject(field.id) }) { Text("رفض") }
                        }
                    }
                }
            }
        }

        item { SectionTitle("النزاعات (${disputes.size})") }
        if (disputes.isEmpty()) {
            item { Text("مفيش نزاعات") }
        }
        items(disputes, key = { "d_${it.id}" }) { booking ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "${booking.fieldName} • ${booking.date} ${booking.startTime}", fontWeight = FontWeight.Bold)
                    Text(
                        text = "اللاعب: ${booking.playerName} • الكود: ${booking.bookingCode}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "السبب: ${booking.disputeReason ?: "-"} • قبل النزاع: ${booking.disputeFromStatus ?: "-"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (booking.status == BookingStatus.DISPUTED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.resolve(booking.id, inFavorOfPlayer = true) }) { Text("لصالح اللاعب") }
                            OutlinedButton(onClick = { viewModel.resolve(booking.id, inFavorOfPlayer = false) }) { Text("لصالح المالك") }
                        }
                    } else {
                        Text(
                            text = "اتحل: ${booking.disputeResolution ?: "-"} ← الحالة: ${booking.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

private fun fieldStatusLabel(status: String): String = when (status) {
    FieldStatus.APPROVED -> "معتمد"
    FieldStatus.PENDING -> "قيد المراجعة"
    FieldStatus.REJECTED -> "مرفوض"
    else -> status
}
