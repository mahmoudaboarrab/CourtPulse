package com.courtpulse.app.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.data.fake.FakeAccounts
import com.courtpulse.app.data.model.UserRole

@Composable
fun LoginScreen(vm: AppViewModel) {
    var phone by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    var role by rememberSaveable { mutableStateOf(UserRole.PLAYER) }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("CourtPulse", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text("احجز ملعبك في ثواني", color = Muted)
        MessageBanner(vm.message, vm.messageIsError) { vm.clearMessage() }

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("رقم الموبايل") },
            singleLine = true,
            enabled = !sent,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth().testTag("phone")
        )
        if (!sent) {
            Button(
                onClick = { vm.sendOtp(phone) { sent = true } },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().testTag("send_otp")
            ) { Text("إرسال الكود") }
        } else {
            OutlinedTextField(
                value = otp,
                onValueChange = { otp = it },
                label = { Text("كود التحقق (التجريبي 123456)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("otp")
            )
            Text("نوع الحساب", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = role == UserRole.PLAYER,
                    onClick = { role = UserRole.PLAYER },
                    label = { Text("لاعب") },
                    modifier = Modifier.testTag("role_player")
                )
                FilterChip(
                    selected = role == UserRole.OWNER,
                    onClick = { role = UserRole.OWNER },
                    label = { Text("صاحب ملعب") },
                    modifier = Modifier.testTag("role_owner")
                )
            }
            Button(
                onClick = { vm.verifyOtp(phone, otp, role) },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().testTag("verify_otp")
            ) { Text("دخول") }
            TextButton(onClick = { sent = false; otp = "" }) { Text("تغيير الرقم") }
        }

        if (BuildConfig.USE_FAKE_BACKEND) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Text("دخول سريع (بيانات تجريبية)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FakeAccounts.all.forEach { a ->
                OutlinedButton(
                    onClick = { vm.quickLogin(a) },
                    enabled = !vm.busy,
                    modifier = Modifier.fillMaxWidth().testTag("quick_${a.uid}")
                ) { Text("${a.label} • ${a.phone}") }
            }
            TextButton(onClick = { vm.resetFakeData() }, modifier = Modifier.testTag("reset_seed")) {
                Text("إعادة تهيئة البيانات التجريبية")
            }
        }
    }
}
