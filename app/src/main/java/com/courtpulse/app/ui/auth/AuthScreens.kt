package com.courtpulse.app.ui.auth

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.R
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.GoogleAccount
import com.courtpulse.app.domain.normalizeEgyptianMobile
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.components.BackButton
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.OtpInput
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

// ───────────────────────────── Shared bits ─────────────────────────────

/** "عربي / EN" pill (Splash header, Banned screen). */
@Composable
fun LanguagePill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CpShapes.full).background(CpColors.SurfaceContainer).border(1.dp, CpColors.OutlineVariant, CpShapes.full)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Icon(Icons.Outlined.Language, null, tint = CpColors.Primary, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.lang_toggle), style = CpTheme.type.labelMd, color = CpColors.OnSurface)
    }
}

/** Header used by Login / Terms: back button + primary label at the other end. */
@Composable
private fun AuthHeader(label: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onBack)
        Text(label, style = CpTheme.type.labelMd, color = CpColors.Primary)
    }
}

// ───────────────────────────── 1. Splash + Welcome ─────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SplashScreen(onStart: () -> Unit, onToggleLanguage: () -> Unit, onDevTools: () -> Unit) {
    FullScreenBox {
        Image(
            painterResource(R.drawable.court_1_1), stringResource(R.string.splash_image_cd),
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(CpColors.Surface.copy(alpha = 0.75f), CpColors.Surface.copy(alpha = 0.55f), CpColors.Surface),
                ),
            ),
        )
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = CpSpacing.page)) {
            Row(
                Modifier.fillMaxWidth().padding(top = CpSpacing.xl),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LanguagePill(onToggleLanguage)
                Row(
                    Modifier.clip(CpShapes.full).background(CpColors.SurfaceContainer)
                        .border(1.dp, CpColors.OutlineVariant, CpShapes.full)
                        .padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(CpColors.Primary))
                    Text(stringResource(R.string.splash_ready), style = CpTheme.type.labelSm, color = CpColors.OnSurface)
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Long-press the logo → hidden Dev Tools.
                Box(
                    Modifier.size(80.dp).clip(CpShapes.xl).background(CpColors.SurfaceContainer)
                        .border(1.dp, CpColors.Primary.copy(alpha = 0.4f), CpShapes.xl)
                        .combinedClickable(onClick = {}, onLongClick = onDevTools),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.SportsSoccer, null, tint = CpColors.Primary, modifier = Modifier.size(44.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text("CourtPulse", style = CpTheme.type.displayLgMobile, color = CpColors.OnSurface)
                    Text(
                        stringResource(R.string.splash_tagline), style = CpTheme.type.headlineMd, color = CpColors.Primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.splash_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp),
                    )
                }
            }
            CpButton(
                stringResource(R.string.action_start), onStart,
                Modifier.fillMaxWidth().padding(bottom = CpSpacing.xl), size = BtnSize.Lg,
            )
        }
    }
}

// ───────────────────────────── 3. Terms & cancellation policy ─────────────────────────────

@Composable
fun TermsScreen(onBack: () -> Unit, onAccept: () -> Unit) {
    FullScreenBox {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            AuthHeader(stringResource(R.string.terms_header), onBack)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg, Alignment.CenterVertically),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                    Text(stringResource(R.string.terms_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
                    Text(stringResource(R.string.terms_intro), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                }
                CpCard(gap = CpSpacing.lg) {
                    TermRule(
                        Icons.Outlined.Schedule, CpColors.Primary, CpColors.Primary.copy(alpha = 0.15f),
                        stringResource(R.string.terms_cancel_title), stringResource(R.string.terms_cancel_body), strongBody = true,
                    )
                    HDivider()
                    TermRule(
                        Icons.Outlined.Gavel, CpColors.Error, CpColors.Error.copy(alpha = 0.15f),
                        stringResource(R.string.terms_strikes_title), stringResource(R.string.terms_strikes_body),
                    )
                    HDivider()
                    TermRule(
                        Icons.Outlined.VerifiedUser, CpColors.Primary, CpColors.SurfaceContainerHigh,
                        stringResource(R.string.terms_arrival_title), stringResource(R.string.terms_arrival_body),
                    )
                }
            }
            CpButton(stringResource(R.string.terms_accept), onAccept, Modifier.fillMaxWidth(), size = BtnSize.Lg)
        }
    }
}

@Composable
private fun TermRule(
    icon: ImageVector, tint: androidx.compose.ui.graphics.Color, container: androidx.compose.ui.graphics.Color,
    title: String, body: String, strongBody: Boolean = false,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
        IconTile(icon, tint, container = container)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
            Text(title, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
            Text(body, style = CpTheme.type.bodyMd, color = if (strongBody) CpColors.OnSurface else CpColors.OnSurfaceVariant)
        }
    }
}

// ───────────────────────────── 2. Email + OTP login ─────────────────────────────

data class LoginUi(
    val email: String = "",
    val sentTo: String? = null,
    val otp: String = "",
    val otpError: Boolean = false,
    /** Wall-clock millis when "resend" becomes available (30 s cooldown). */
    val resendAt: Long = 0L,
    val googlePicker: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(LoginUi())
    val ui: StateFlow<LoginUi> = _ui.asStateFlow()
    val googleAccounts: List<GoogleAccount> = auth.googleAccounts()

    fun setEmail(v: String) = _ui.update { it.copy(email = v) }

    fun setOtp(v: String) {
        _ui.update { it.copy(otp = v, otpError = false) }
        if (v.length == 6 && _ui.value.sentTo != null) verify()
    }

    fun sendCode() {
        val email = _ui.value.email.trim()
        action("send") {
            auth.requestOtp(email)
            _ui.update { it.copy(sentTo = email, otp = "", otpError = false, resendAt = System.currentTimeMillis() + RESEND_MS) }
            toast(R.string.login_code_sent, email)
        }
    }

    fun verify() {
        val s = _ui.value
        val email = s.sentTo ?: return
        action("verify", onError = { code -> if (code == ErrorCode.INVALID_OTP) _ui.update { it.copy(otpError = true) } }) {
            auth.verifyOtp(email, s.otp)
        }
    }

    fun showGoogle(show: Boolean) = _ui.update { it.copy(googlePicker = show) }

    fun google(account: GoogleAccount) {
        showGoogle(false)
        action("google") { auth.signInWithGoogle(account) }
    }

    companion object {
        const val RESEND_MS = 30_000L
    }
}

@Composable
fun LoginScreen(onBack: () -> Unit, vm: LoginViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ui.resendAt) {
        while (System.currentTimeMillis() < ui.resendAt) {
            now = System.currentTimeMillis()
            delay(250)
        }
        now = System.currentTimeMillis()
    }
    val remaining = ((ui.resendAt - now).coerceAtLeast(0) + 999) / 1000

    FullScreenBox {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            AuthHeader("CourtPulse", onBack)
            Column(
                Modifier.fillMaxWidth().padding(vertical = CpSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                    Text(stringResource(R.string.login_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
                    Text(stringResource(R.string.login_subtitle), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                }
                // Email
                CpCard(gap = CpSpacing.md) {
                    CpTextField(
                        ui.email, vm::setEmail,
                        label = stringResource(R.string.login_email_label),
                        placeholder = "name@example.com", ltr = true, mono = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                    )
                    CpButton(
                        stringResource(R.string.login_send_code), vm::sendCode, Modifier.fillMaxWidth(),
                        loading = busy == "send", enabled = ui.email.isNotBlank(),
                    )
                }
                // OTP (enabled once a code was sent)
                val otpEnabled = ui.sentTo != null
                CpCard(gap = CpSpacing.md, modifier = Modifier.alpha(if (otpEnabled) 1f else 0.55f)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.login_otp_label), style = CpTheme.type.labelMd, color = CpColors.OnSurface,
                            modifier = Modifier.weight(1f),
                        )
                        val canResend = otpEnabled && remaining == 0L && busy == null
                        Text(
                            if (otpEnabled && remaining > 0) stringResource(R.string.login_resend_in, "0:" + remaining.toString().padStart(2, '0'))
                            else stringResource(R.string.login_resend),
                            style = CpTheme.type.labelMd,
                            color = if (canResend) CpColors.Primary else CpColors.OnSurfaceVariant,
                            modifier = Modifier.clip(CpShapes.sm).clickable(enabled = canResend, role = Role.Button, onClick = vm::sendCode)
                                .padding(CpSpacing.xs),
                        )
                    }
                    if (otpEnabled) {
                        OtpInput(ui.otp, vm::setOtp, isError = ui.otpError)
                    } else {
                        OtpInput("", {}, isError = false)
                    }
                    if (ui.otpError) {
                        Text(stringResource(R.string.err_invalid_otp), style = CpTheme.type.bodySm, color = CpColors.Error)
                    }
                    if (BuildConfig.DEBUG && otpEnabled) {
                        Text(stringResource(R.string.login_debug_otp_hint, "123456"), style = CpTheme.type.bodySm, color = CpColors.Warning)
                    }
                    CpButton(
                        stringResource(R.string.login_verify), vm::verify, Modifier.fillMaxWidth(),
                        enabled = otpEnabled && ui.otp.length == 6, loading = busy == "verify",
                    )
                }
            }
            // Google
            Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                    HDivider(Modifier.weight(1f))
                    Text(stringResource(R.string.login_or), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    HDivider(Modifier.weight(1f))
                }
                GoogleButton(loading = busy == "google") { vm.showGoogle(true) }
            }
        }
    }

    if (ui.googlePicker) {
        CpDialog(
            title = stringResource(R.string.google_picker_title),
            body = stringResource(R.string.google_picker_body),
            onDismiss = { vm.showGoogle(false) },
        ) {
            vm.googleAccounts.forEach { acc ->
                Row(
                    Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                        .border(1.dp, CpColors.OutlineVariant, CpShapes.md)
                        .clickable(role = Role.Button) { vm.google(acc) }.padding(CpSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(CpColors.Primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(acc.name.take(1), style = CpTheme.type.titleMd, color = CpColors.Primary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(acc.name, style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1)
                        LtrText(acc.email, CpTheme.type.monoSm, CpColors.OnSurfaceVariant)
                    }
                }
            }
            CpButton(stringResource(R.string.action_cancel), { vm.showGoogle(false) }, Modifier.fillMaxWidth(), style = BtnStyle.Muted)
        }
    }
}

/** `button-secondary`: surface-container-high, outline border, rounded-md, Google mark. */
@Composable
private fun GoogleButton(loading: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
            .border(1.dp, CpColors.Outline, CpShapes.md)
            .clickable(enabled = !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = CpSpacing.lg, vertical = CpSpacing.md).height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_google), null, Modifier.size(20.dp))
        Text(stringResource(R.string.login_google), style = CpTheme.type.labelLg, color = CpColors.OnSurface)
    }
}

// ───────────────────────────── 4. Blocking mobile-number step ─────────────────────────────

/**
 * Shown by AppRoot before any other graph while the signed-in account has no valid Egyptian mobile
 * (new sign-ups and old accounts). Saving updates the session user, so AppRoot moves on by itself.
 */
@HiltViewModel
class PhoneRequiredViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _phone = MutableStateFlow("")
    val phone: StateFlow<String> = _phone.asStateFlow()
    private val _showError = MutableStateFlow(false)
    val showError: StateFlow<Boolean> = _showError.asStateFlow()

    fun setPhone(v: String) {
        _phone.value = v.filter { it.isDigit() || it == '+' }.take(15)
        _showError.value = false
    }

    fun save() {
        val p = _phone.value
        // Same rule as the repository (normalizeEgyptianMobile); checked here too for an inline error.
        if (normalizeEgyptianMobile(p) == null) {
            _showError.value = true
            return
        }
        action("save", onError = { code -> if (code == ErrorCode.INVALID_PHONE) _showError.value = true }) {
            auth.updatePhone(p)
        }
    }
}

@Composable
fun PhoneRequiredScreen(onLogout: () -> Unit, vm: PhoneRequiredViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val phone by vm.phone.collectAsStateWithLifecycle()
    val showError by vm.showError.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    FullScreenBox {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
        ) {
            IconTile(Icons.Outlined.PhoneAndroid, CpColors.Primary, container = CpColors.Primary.copy(alpha = 0.15f))
            Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(stringResource(R.string.phone_required_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
                Text(stringResource(R.string.phone_required_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            }
            CpCard(gap = CpSpacing.md) {
                CpTextField(
                    phone, vm::setPhone, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.profile_phone), placeholder = "01X XXXX XXXX", ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                    isError = showError,
                )
                if (showError) {
                    Text(stringResource(R.string.err_invalid_phone), style = CpTheme.type.bodySm, color = CpColors.Error)
                }
                CpButton(
                    stringResource(R.string.action_save), vm::save, Modifier.fillMaxWidth(),
                    enabled = phone.isNotBlank(), loading = busy == "save",
                )
            }
            CpButton(
                stringResource(R.string.action_logout), onLogout, Modifier.fillMaxWidth(),
                style = BtnStyle.Muted, enabled = busy == null,
            )
        }
    }
}
