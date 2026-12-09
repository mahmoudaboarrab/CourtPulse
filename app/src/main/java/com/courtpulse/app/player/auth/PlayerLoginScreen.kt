package com.courtpulse.app.player.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerOutlinedButton
import com.courtpulse.app.player.components.PlayerPrimaryButton
import com.courtpulse.app.player.components.PlayerTextField
import com.courtpulse.app.player.components.PlayerTextStyles
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import android.util.Log
import com.courtpulse.app.dev.TestAccounts
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private const val OTP_LENGTH = 6
private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/**
 * شاشة Player 2 من 11: تسجيل الدخول بالبريد + كود تحقق 6 أرقام (التصميم: 2._email_otp.html).
 * UI فقط بـ state محلي — أي كود من 6 أرقام بيعدّي.
 * TODO(Backend): ربط إرسال/التحقق من OTP و Google Sign-In عبر FirebaseAuth داخل PlayerAuthViewModel.
 */
@Composable
fun PlayerLoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
    // حساب صاحب ملعب (حسابات الاختبار في Debug) بيروح على Owner Dashboard.
    onOwnerLoggedIn: () -> Unit = onLoggedIn
) {
    var email by rememberSaveable { mutableStateOf("") }
    var codeSent by rememberSaveable { mutableStateOf(false) }
    var otp by rememberSaveable { mutableStateOf("") }
    val emailValid = EMAIL_REGEX.matches(email.trim())

    // حسابات الاختبار (@example.com) — Debug بس (ENABLED = false في Release): دخول مباشر بالإيميل والباسورد من غير OTP.
    val isTestAccount = TestAccounts.ENABLED && TestAccounts.isTestAccount(email)
    var password by rememberSaveable { mutableStateOf("") }
    var signingIn by rememberSaveable { mutableStateOf(false) }
    var loginError by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "CourtPulse",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "تسجيل الدخول",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "سجّل ببريدك الإلكتروني لاستلام كود التحقق المكون من 6 أرقام.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PlayerTextField(
                value = email,
                onValueChange = {
                    email = it
                    if (codeSent) {
                        codeSent = false
                        otp = ""
                    }
                },
                label = "البريد الإلكتروني",
                placeholder = "name@example.com",
                leadingIcon = PlayerIcons.Mail,
                keyboardType = KeyboardType.Email,
                isError = email.isNotBlank() && !emailValid,
                supportingText = if (email.isNotBlank() && !emailValid) "صيغة البريد غير صحيحة" else null
            )
            if (isTestAccount) {
                PlayerTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        loginError = null
                    },
                    label = "كلمة المرور",
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = loginError != null,
                    supportingText = loginError ?: "حساب اختبار: دخول مباشر من غير كود تحقق"
                )
                PlayerPrimaryButton(
                    text = if (signingIn) "جاري الدخول..." else "دخول",
                    onClick = {
                        signingIn = true
                        loginError = null
                        scope.launch {
                            try {
                                when (TestAccounts.signIn(email, password)) {
                                    TestAccounts.Role.OWNER -> onOwnerLoggedIn()
                                    TestAccounts.Role.PLAYER -> onLoggedIn()
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("PlayerLogin", "Test account sign-in failed", e)
                                loginError = "فشل الدخول: اتأكد من الباسورد وإن Email/Password متفعّل في Firebase"
                            } finally {
                                signingIn = false
                            }
                        }
                    },
                    enabled = emailValid && password.isNotEmpty() && !signingIn
                )
            } else if (!codeSent) {
                PlayerPrimaryButton(
                    text = "إرسال كود التحقق",
                    onClick = { codeSent = true },
                    enabled = emailValid
                )
            } else {
                Text(
                    text = "أدخل كود التحقق (6 أرقام)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "اتبعت الكود على ${email.trim()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OtpInput(value = otp, onValueChange = { otp = it })
                TextButton(onClick = { otp = "" }) {
                    Text(text = "إعادة إرسال الكود", color = MaterialTheme.colorScheme.primary)
                }
                PlayerPrimaryButton(
                    text = "تأكيد ودخول",
                    onClick = onLoggedIn,
                    enabled = otp.length == OTP_LENGTH
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "أو المتابعة باستخدام",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            }
            PlayerOutlinedButton(
                text = "Google",
                onClick = onLoggedIn,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

/** خانات OTP — دايمًا LTR عشان الأرقام تتكتب من الشمال لليمين حتى في RTL. */
@Composable
private fun OtpInput(value: String, onValueChange: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(OTP_LENGTH)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { _ ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(OTP_LENGTH) { index ->
                        val digit = value.getOrNull(index)?.toString().orEmpty()
                        val isCurrent = index == value.length
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent || digit.isNotEmpty()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = digit, style = PlayerTextStyles.MonoLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerLoginScreenPreview() {
    PlayerTheme {
        PlayerLoginScreen(onBack = {}, onLoggedIn = {})
    }
}
