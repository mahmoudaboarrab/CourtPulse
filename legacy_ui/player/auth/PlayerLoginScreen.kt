package com.courtpulse.app.player.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.courtpulse.app.data.fake.FakeAccounts
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.data.repository.toUserMessage
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerOutlinedButton
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerTextField
import com.courtpulse.app.player.components.PlayerTopBar
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private const val OTP_LENGTH = 6

/**
 * تسجيل الدخول برقم الموبايل + OTP (6 أرقام) + اختيار الدور (لاعب / صاحب ملعب).
 * الأدمن بيتحدد من السيرفر (رقم الأدمن بيدخل لوحة الأدمن مهما كان الاختيار).
 * [quickAccounts] (Debug + Fake بس): دخول بضغطة على أي حساب تجريبي من غير مسح بيانات التطبيق.
 */
@Composable
fun PlayerLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: (activeRole: String) -> Unit,
    sendOtp: suspend (phone: String) -> Unit,
    verifyOtp: suspend (phone: String, otp: String, role: String) -> String,
    quickAccounts: List<FakeAccounts.Account> = emptyList(),
    otpHint: String? = null,
    onResetData: (() -> Unit)? = null
) {
    var phone by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.PLAYER) }
    var codeSent by rememberSaveable { mutableStateOf(false) }
    var otp by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val phoneValid = phone.count { it.isDigit() } >= 10

    fun run(block: suspend () -> Unit) {
        if (loading) return
        loading = true
        error = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        PlayerTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "CourtPulse",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = "تسجيل الدخول", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "سجّل برقم موبايلك وهيوصلك كود تحقق من 6 أرقام.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(text = "هتدخل كـ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(UserRole.PLAYER to "لاعب", UserRole.OWNER to "صاحب ملعب").forEach { (value, label) ->
                    if (role == value) {
                        PlayerPrimaryButton(text = label, onClick = {}, icon = PlayerIcons.Check, modifier = Modifier.weight(1f))
                    } else {
                        PlayerOutlinedButton(text = label, onClick = { role = value }, modifier = Modifier.weight(1f))
                    }
                }
            }

            PlayerTextField(
                value = phone,
                onValueChange = {
                    phone = it.filter { c -> c.isDigit() }.take(15)
                    if (codeSent) {
                        codeSent = false
                        otp = ""
                    }
                },
                label = "رقم الموبايل",
                placeholder = "01xxxxxxxxx",
                leadingIcon = PlayerIcons.Person,
                keyboardType = KeyboardType.Phone,
                isError = phone.isNotBlank() && !phoneValid,
                supportingText = if (phone.isNotBlank() && !phoneValid) "رقم الموبايل لازم يكون 10 أرقام على الأقل" else null
            )

            if (!codeSent) {
                PlayerPrimaryButton(
                    text = if (loading) "جاري الإرسال..." else "إرسال كود التحقق",
                    onClick = { run { sendOtp(phone); codeSent = true } },
                    enabled = phoneValid && !loading
                )
            } else {
                PlayerTextField(
                    value = otp,
                    onValueChange = { otp = it.filter { c -> c.isDigit() }.take(OTP_LENGTH) },
                    label = "كود التحقق (6 أرقام)",
                    keyboardType = KeyboardType.NumberPassword,
                    supportingText = otpHint ?: "اتبعت الكود على $phone"
                )
                TextButton(onClick = { otp = ""; run { sendOtp(phone) } }) {
                    Text(text = "إعادة إرسال الكود", color = MaterialTheme.colorScheme.primary)
                }
                PlayerPrimaryButton(
                    text = if (loading) "جاري الدخول..." else "تأكيد ودخول",
                    onClick = { run { onLoggedIn(verifyOtp(phone, otp, role)) } },
                    enabled = otp.length == OTP_LENGTH && !loading
                )
            }

            error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            if (quickAccounts.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "حسابات تجريبية (Debug) — دخول سريع",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                quickAccounts.forEach { account ->
                    PlayerOutlinedButton(
                        text = "${account.label} • ${account.phone}",
                        onClick = { run { onLoggedIn(verifyOtp(account.phone, FakeAccounts.FAKE_OTP, account.role)) } },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                onResetData?.let { reset ->
                    TextButton(onClick = reset) {
                        Text(text = "إعادة تهيئة البيانات الوهمية", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
