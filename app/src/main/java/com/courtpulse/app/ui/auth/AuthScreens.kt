package com.courtpulse.app.ui.auth

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.courtpulse.app.R
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.data.auth.OtpManager
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.AuthRules
import com.courtpulse.app.domain.GoogleAccount
import com.courtpulse.app.domain.OtpPurpose
import com.courtpulse.app.domain.PasswordRule
import com.courtpulse.app.domain.SignUpForm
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

/** Header used by the auth screens / Terms: back button + primary label at the other end. */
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

/** Scrollable auth page: header, optional icon, title + subtitle, then the content. */
@Composable
private fun AuthPage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    FullScreenBox {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            AuthHeader("CourtPulse", onBack)
            Column(
                Modifier.fillMaxWidth().padding(top = CpSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
            ) {
                if (icon != null) {
                    IconTile(
                        icon, CpColors.Primary, Modifier.padding(bottom = CpSpacing.sm),
                        size = 56.dp, iconSize = 30.dp, shape = CpShapes.lg,
                    )
                }
                Text(title, style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
                Text(subtitle, style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Text(
        text, style = CpTheme.type.labelMd, color = if (enabled) CpColors.Primary else CpColors.OnSurfaceVariant,
        modifier = Modifier.clip(CpShapes.sm).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(CpSpacing.xs),
    )
}

private const val EMAIL_MAX = 120
private const val SECRET_MAX = 64

@Composable
private fun EmailField(
    value: String,
    onChange: (String) -> Unit,
    showError: Boolean,
    imeAction: ImeAction = ImeAction.Next,
) {
    CpTextField(
        value, { onChange(it.trim().take(EMAIL_MAX)) }, Modifier.fillMaxWidth(),
        label = stringResource(R.string.login_email_label), placeholder = "name@example.com", ltr = true, mono = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = imeAction),
        isError = showError, supportingText = if (showError) stringResource(R.string.err_invalid_email) else null,
    )
}

/** Secret field with the 👁 show/hide toggle. */
@Composable
private fun SecretField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    isError: Boolean = false,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    CpTextField(
        value, { onChange(it.take(SECRET_MAX)) }, Modifier.fillMaxWidth(), label = label, ltr = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        isError = isError, supportingText = supportingText,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button) { visible = !visible },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    stringResource(if (visible) R.string.auth_hide_pwd else R.string.auth_show_pwd),
                    tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(22.dp),
                )
            }
        },
    )
}

/** Live checklist of the password rules (instant validation on sign-up / reset). */
@Composable
private fun PasswordChecklist(typed: String) {
    val missing = AuthRules.missingPasswordRules(typed)
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        PasswordRule.entries.forEach { rule ->
            val ok = rule !in missing
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Icon(
                    if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
                    tint = if (ok) CpColors.Primary else CpColors.OnSurfaceVariant, modifier = Modifier.size(16.dp),
                )
                Text(
                    when (rule) {
                        PasswordRule.MIN_LENGTH -> stringResource(R.string.rule_min_length, AuthRules.MIN_PASSWORD_LENGTH)
                        PasswordRule.UPPERCASE -> stringResource(R.string.rule_upper)
                        PasswordRule.LOWERCASE -> stringResource(R.string.rule_lower)
                        PasswordRule.DIGIT -> stringResource(R.string.rule_digit)
                    },
                    style = CpTheme.type.bodySm, color = if (ok) CpColors.OnSurface else CpColors.OnSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CheckRow(checked: Boolean, onToggle: () -> Unit, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CpShapes.sm).clickable(role = Role.Checkbox, onClick = onToggle).padding(end = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked, onCheckedChange = null, modifier = Modifier.padding(CpSpacing.sm),
            colors = CheckboxDefaults.colors(checkedColor = CpColors.Primary, uncheckedColor = CpColors.Outline),
        )
        Text(text, style = CpTheme.type.labelMd, color = CpColors.OnSurface)
    }
}

/** "Resend" link with the 60 s countdown. [resendAt] is wall-clock millis. */
@Composable
private fun ResendLink(resendAt: Long, enabled: Boolean, onResend: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(resendAt) {
        while (System.currentTimeMillis() < resendAt) {
            now = System.currentTimeMillis()
            delay(250)
        }
        now = System.currentTimeMillis()
    }
    val remaining = ((resendAt - now).coerceAtLeast(0) + 999) / 1000
    TextLink(
        if (remaining > 0) {
            stringResource(R.string.login_resend_in, "${remaining / 60}:" + (remaining % 60).toString().padStart(2, '0'))
        } else {
            stringResource(R.string.login_resend)
        },
        onResend, enabled = enabled && remaining == 0L,
    )
}

/** 6 code boxes + resend timer + validity note (+ the live code on debug builds of the fake backend). */
@Composable
private fun OtpCard(
    code: String,
    onCode: (String) -> Unit,
    codeError: Boolean,
    resendAt: Long,
    resendEnabled: Boolean,
    onResend: () -> Unit,
    debugCode: String?,
) {
    CpCard(gap = CpSpacing.md) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.login_otp_label), style = CpTheme.type.labelMd, color = CpColors.OnSurface,
                modifier = Modifier.weight(1f),
            )
            ResendLink(resendAt, resendEnabled, onResend)
        }
        OtpInput(code, onCode, isError = codeError)
        Text(
            stringResource(R.string.verify_validity, (OtpManager.TTL_MS / 60_000L).toInt()),
            style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
        )
        if (debugCode != null) {
            Text(stringResource(R.string.login_debug_otp_hint, debugCode), style = CpTheme.type.bodySm, color = CpColors.Warning)
        }
    }
}

private val OTP_ERRORS = setOf(ErrorCode.INVALID_OTP, ErrorCode.OTP_EXPIRED, ErrorCode.TOO_MANY_OTP_ATTEMPTS)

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

// ───────────────────────────── 2. Terms & cancellation policy ─────────────────────────────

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
    icon: ImageVector, tint: Color, container: Color,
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

// ───────────────────────────── 3. Login (e-mail + password) ─────────────────────────────

data class LoginUi(
    val email: String = "",
    val typed: String = "",
    val rememberMe: Boolean = true,
    /** Set by the first submit: from then on every field shows its error. */
    val submitted: Boolean = false,
    val googlePicker: Boolean = false,
) {
    val emailValid: Boolean get() = AuthRules.isValidEmail(email)
    val emailError: Boolean get() = (submitted || '@' in email) && !emailValid
    val pwdError: Boolean get() = submitted && typed.isEmpty()
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(LoginUi())
    val ui: StateFlow<LoginUi> = _ui.asStateFlow()
    val googleAccounts: List<GoogleAccount> = auth.googleAccounts()

    private val _verify = MutableSharedFlow<String>(extraBufferCapacity = 1)
    /** Correct password but the e-mail was never confirmed: open the code screen. */
    val verify: SharedFlow<String> = _verify.asSharedFlow()

    fun setEmail(v: String) = _ui.update { it.copy(email = v) }
    fun setPwd(v: String) = _ui.update { it.copy(typed = v) }
    fun toggleRememberMe() = _ui.update { it.copy(rememberMe = !it.rememberMe) }

    fun signIn() {
        _ui.update { it.copy(submitted = true) }
        val s = _ui.value
        if (!s.emailValid || s.typed.isEmpty()) return
        action("signin", onError = { code -> if (code == ErrorCode.EMAIL_NOT_VERIFIED) openVerification(s.email) }) {
            // The session switches AppRoot to the app by itself.
            auth.signIn(s.email, s.typed, s.rememberMe)
        }
    }

    private fun openVerification(email: String) {
        viewModelScope.launch {
            // Reuses the saved code while it is still valid (it survives closing the app), else sends a new one.
            runCatching { auth.continueVerification(email) }
            _verify.emit(AuthRules.normalizeEmail(email))
        }
    }

    fun showGoogle(show: Boolean) = _ui.update { it.copy(googlePicker = show) }

    fun google(account: GoogleAccount) {
        showGoogle(false)
        action("google") { auth.signInWithGoogle(account) }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    onForgot: (String) -> Unit,
    onVerify: (String) -> Unit,
    vm: LoginViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.verify.collect { onVerify(it) } }

    AuthPage(stringResource(R.string.login_title), stringResource(R.string.login_subtitle), onBack) {
        CpCard(gap = CpSpacing.md) {
            EmailField(ui.email, vm::setEmail, ui.emailError)
            SecretField(
                ui.typed, vm::setPwd, stringResource(R.string.auth_pwd_label), isError = ui.pwdError,
                supportingText = if (ui.pwdError) stringResource(R.string.err_pwd_required) else null,
                imeAction = ImeAction.Done,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckRow(ui.rememberMe, vm::toggleRememberMe, stringResource(R.string.login_remember))
                TextLink(stringResource(R.string.login_forgot), { onForgot(ui.email) })
            }
            CpButton(
                stringResource(R.string.login_submit), vm::signIn, Modifier.fillMaxWidth(),
                size = BtnSize.Lg, loading = busy == "signin",
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
            HDivider(Modifier.weight(1f))
            Text(stringResource(R.string.login_or), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            HDivider(Modifier.weight(1f))
        }
        GoogleButton(loading = busy == "google") { vm.showGoogle(true) }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.login_no_account), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            TextLink(stringResource(R.string.login_sign_up_now), onSignUp)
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

// ───────────────────────────── 4. Sign up (no mobile number) ─────────────────────────────

data class SignUpUi(
    val name: String = "",
    val email: String = "",
    val typed: String = "",
    val confirm: String = "",
    val agreed: Boolean = false,
    val submitted: Boolean = false,
) {
    val emailValid: Boolean get() = AuthRules.isValidEmail(email)
    val nameError: Boolean get() = submitted && name.isBlank()
    val emailError: Boolean get() = (submitted || '@' in email) && !emailValid
    val pwdError: Boolean get() = submitted && !AuthRules.isStrongPassword(typed)
    val confirmError: Boolean get() = (submitted || confirm.isNotEmpty()) && confirm != typed
    val termsError: Boolean get() = submitted && !agreed
    val valid: Boolean get() = name.isNotBlank() && emailValid && AuthRules.isStrongPassword(typed) && confirm == typed && agreed
}

@HiltViewModel
class SignUpViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(SignUpUi())
    val ui: StateFlow<SignUpUi> = _ui.asStateFlow()
    private val _codeSent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    /** E-mail the verification code was sent to. */
    val codeSent: SharedFlow<String> = _codeSent.asSharedFlow()

    fun setName(v: String) = _ui.update { it.copy(name = v.take(AuthRules.MAX_NAME_LENGTH)) }
    fun setEmail(v: String) = _ui.update { it.copy(email = v) }
    fun setPwd(v: String) = _ui.update { it.copy(typed = v) }
    fun setConfirm(v: String) = _ui.update { it.copy(confirm = v) }
    fun toggleAgreed() = _ui.update { it.copy(agreed = !it.agreed) }

    fun submit() {
        _ui.update { it.copy(submitted = true) }
        val s = _ui.value
        if (!s.valid) return
        action("signup") {
            _codeSent.emit(auth.signUp(SignUpForm(s.name.trim(), s.email, s.typed, s.confirm)))
        }
    }
}

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onTerms: () -> Unit,
    onCodeSent: (String) -> Unit,
    vm: SignUpViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.codeSent.collect { onCodeSent(it) } }

    AuthPage(stringResource(R.string.signup_title), stringResource(R.string.signup_subtitle), onBack) {
        CpCard(gap = CpSpacing.md) {
            CpTextField(
                ui.name, vm::setName, Modifier.fillMaxWidth(),
                label = stringResource(R.string.signup_name_label), placeholder = stringResource(R.string.signup_name_ph),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                isError = ui.nameError, supportingText = if (ui.nameError) stringResource(R.string.err_name_required) else null,
            )
            EmailField(ui.email, vm::setEmail, ui.emailError)
            SecretField(
                ui.typed, vm::setPwd, stringResource(R.string.auth_pwd_label), isError = ui.pwdError,
                supportingText = if (ui.pwdError) stringResource(R.string.err_weak_password) else null,
            )
            PasswordChecklist(ui.typed)
            SecretField(
                ui.confirm, vm::setConfirm, stringResource(R.string.auth_confirm_label), isError = ui.confirmError,
                supportingText = if (ui.confirmError) stringResource(R.string.err_passwords_mismatch) else null,
                imeAction = ImeAction.Done,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CheckRow(ui.agreed, vm::toggleAgreed, stringResource(R.string.signup_terms_agree), Modifier.weight(1f))
                TextLink(stringResource(R.string.signup_terms_view), onTerms)
            }
            if (ui.termsError) {
                Text(stringResource(R.string.err_terms_required), style = CpTheme.type.bodySm, color = CpColors.Error)
            }
            CpButton(
                stringResource(R.string.signup_submit), vm::submit, Modifier.fillMaxWidth(),
                size = BtnSize.Lg, loading = busy == "signup",
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.signup_have_account), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            TextLink(stringResource(R.string.signup_sign_in), onSignIn)
        }
    }
}

// ───────────────────────────── 5. E-mail verification (6-digit code) ─────────────────────────────

data class VerifyUi(
    val email: String = "",
    val code: String = "",
    val codeError: Boolean = false,
    /** Wall-clock millis when "resend" becomes available (60 s after the last code). */
    val resendAt: Long = 0L,
    val changing: Boolean = false,
    val newEmail: String = "",
    val newEmailSubmitted: Boolean = false,
    /** Debug builds only: the saved code, shown as a hint. */
    val debugCode: String? = null,
) {
    val newEmailError: Boolean get() = (newEmailSubmitted || '@' in newEmail) && !AuthRules.isValidEmail(newEmail)
}

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(VerifyUi())
    val ui: StateFlow<VerifyUi> = _ui.asStateFlow()

    fun start(email: String) {
        if (_ui.value.email.isNotEmpty()) return
        _ui.update { it.copy(email = email) }
        // The code is saved on the device: after reopening the app the timer continues where it was.
        viewModelScope.launch { refreshResend() }
    }

    private suspend fun refreshResend() {
        val email = _ui.value.email
        val wait = auth.resendRemainingMs(email, OtpPurpose.VERIFY_EMAIL)
        val hint = auth.debugOtp(email, OtpPurpose.VERIFY_EMAIL)
        _ui.update { it.copy(resendAt = System.currentTimeMillis() + wait, debugCode = hint) }
    }

    fun setCode(v: String) {
        _ui.update { it.copy(code = v, codeError = false) }
        if (v.length == OtpManager.CODE_LENGTH) verify()
    }

    fun verify() {
        val s = _ui.value
        if (s.code.length != OtpManager.CODE_LENGTH) {
            _ui.update { it.copy(codeError = true) }
            return
        }
        action("verify", onError = { c -> if (c in OTP_ERRORS) _ui.update { it.copy(codeError = true) } }) {
            // Signs in: AppRoot moves on to the photo step / the app by itself.
            auth.verifyEmail(s.email, s.code)
        }
    }

    fun resend() = action("resend") {
        val email = _ui.value.email
        auth.resendVerificationCode(email)
        _ui.update { it.copy(code = "", codeError = false) }
        refreshResend()
        toast(R.string.login_code_sent, email)
    }

    fun showChange(show: Boolean) = _ui.update { it.copy(changing = show, newEmail = "", newEmailSubmitted = false) }
    fun setNewEmail(v: String) = _ui.update { it.copy(newEmail = v) }

    fun changeEmail() {
        _ui.update { it.copy(newEmailSubmitted = true) }
        val s = _ui.value
        if (!AuthRules.isValidEmail(s.newEmail)) return
        action("change") {
            val email = auth.changeSignUpEmail(s.email, s.newEmail)
            _ui.update { it.copy(email = email, changing = false, code = "", codeError = false) }
            refreshResend()
            toast(R.string.login_code_sent, email)
        }
    }
}

@Composable
fun VerifyEmailScreen(email: String, onBack: () -> Unit, vm: VerifyEmailViewModel = hiltViewModel()) {
    CollectMessages(vm)
    LaunchedEffect(email) { vm.start(email) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    AuthPage(
        stringResource(R.string.verify_title), stringResource(R.string.verify_body, ui.email), onBack,
        icon = Icons.Outlined.MarkEmailRead,
    ) {
        OtpCard(
            ui.code, vm::setCode, ui.codeError, ui.resendAt, resendEnabled = busy == null, onResend = vm::resend,
            debugCode = ui.debugCode,
        )
        CpButton(
            stringResource(R.string.verify_submit), vm::verify, Modifier.fillMaxWidth(), size = BtnSize.Lg,
            enabled = ui.code.length == OtpManager.CODE_LENGTH, loading = busy == "verify",
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextLink(stringResource(R.string.verify_change_email), { vm.showChange(true) }, enabled = busy == null)
        }
    }

    if (ui.changing) {
        CpDialog(
            title = stringResource(R.string.verify_change_email),
            body = stringResource(R.string.verify_change_body),
            onDismiss = { vm.showChange(false) },
        ) {
            EmailField(ui.newEmail, vm::setNewEmail, ui.newEmailError, imeAction = ImeAction.Done)
            CpButton(
                stringResource(R.string.verify_change_send), vm::changeEmail, Modifier.fillMaxWidth(),
                loading = busy == "change",
            )
            CpButton(stringResource(R.string.action_cancel), { vm.showChange(false) }, Modifier.fillMaxWidth(), style = BtnStyle.Muted)
        }
    }
}

// ───────────────────────────── 6. Forgot password → code → new password ─────────────────────────────

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()
    private val _submitted = MutableStateFlow(false)
    val submitted: StateFlow<Boolean> = _submitted.asStateFlow()
    private val _codeSent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val codeSent: SharedFlow<String> = _codeSent.asSharedFlow()
    private var prefilled = false

    fun prefill(v: String) {
        if (prefilled) return
        prefilled = true
        _email.value = v.trim()
    }

    fun setEmail(v: String) { _email.value = v }

    fun send() {
        _submitted.value = true
        val e = _email.value
        if (!AuthRules.isValidEmail(e)) return
        val normalized = AuthRules.normalizeEmail(e)
        // RESEND_TOO_SOON: a code went out less than a minute ago, so continue with that one.
        action("send", onError = { c -> if (c == ErrorCode.RESEND_TOO_SOON) _codeSent.tryEmit(normalized) }) {
            auth.requestPasswordReset(e)
            _codeSent.emit(normalized)
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    initialEmail: String,
    onBack: () -> Unit,
    onCodeSent: (String) -> Unit,
    vm: ForgotPasswordViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    LaunchedEffect(initialEmail) { vm.prefill(initialEmail) }
    LaunchedEffect(vm) { vm.codeSent.collect { onCodeSent(it) } }
    val email by vm.email.collectAsStateWithLifecycle()
    val submitted by vm.submitted.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val emailError = (submitted || '@' in email) && !AuthRules.isValidEmail(email)

    AuthPage(
        stringResource(R.string.forgot_title), stringResource(R.string.forgot_body), onBack,
        icon = Icons.Outlined.LockReset,
    ) {
        CpCard(gap = CpSpacing.md) {
            EmailField(email, vm::setEmail, emailError, imeAction = ImeAction.Send)
            CpButton(
                stringResource(R.string.forgot_send), vm::send, Modifier.fillMaxWidth(), size = BtnSize.Lg,
                loading = busy == "send",
            )
        }
    }
}

data class ResetUi(
    val email: String = "",
    val code: String = "",
    val codeError: Boolean = false,
    val typed: String = "",
    val confirm: String = "",
    val submitted: Boolean = false,
    val resendAt: Long = 0L,
    val done: Boolean = false,
    /** Debug builds only: the saved code, shown as a hint. */
    val debugCode: String? = null,
) {
    val pwdError: Boolean get() = submitted && !AuthRules.isStrongPassword(typed)
    val confirmError: Boolean get() = (submitted || confirm.isNotEmpty()) && confirm != typed
}

@HiltViewModel
class ResetPasswordViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(ResetUi())
    val ui: StateFlow<ResetUi> = _ui.asStateFlow()

    fun start(email: String) {
        if (_ui.value.email.isNotEmpty()) return
        _ui.update { it.copy(email = email) }
        viewModelScope.launch { refreshResend() }
    }

    private suspend fun refreshResend() {
        val email = _ui.value.email
        val wait = auth.resendRemainingMs(email, OtpPurpose.RESET_PASSWORD)
        val hint = auth.debugOtp(email, OtpPurpose.RESET_PASSWORD)
        _ui.update { it.copy(resendAt = System.currentTimeMillis() + wait, debugCode = hint) }
    }

    fun setCode(v: String) = _ui.update { it.copy(code = v, codeError = false) }
    fun setPwd(v: String) = _ui.update { it.copy(typed = v) }
    fun setConfirm(v: String) = _ui.update { it.copy(confirm = v) }

    fun resend() = action("resend") {
        val email = _ui.value.email
        auth.requestPasswordReset(email)
        _ui.update { it.copy(code = "", codeError = false) }
        refreshResend()
        toast(R.string.login_code_sent, email)
    }

    fun submit() {
        _ui.update { it.copy(submitted = true, codeError = it.code.length != OtpManager.CODE_LENGTH) }
        val s = _ui.value
        if (s.codeError || !AuthRules.isStrongPassword(s.typed) || s.confirm != s.typed) return
        action("reset", onError = { c -> if (c in OTP_ERRORS) _ui.update { it.copy(codeError = true) } }) {
            auth.resetPassword(s.email, s.code, s.typed, s.confirm)
            _ui.update { it.copy(done = true) }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    email: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: ResetPasswordViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    LaunchedEffect(email) { vm.start(email) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    if (ui.done) {
        AuthPage(
            stringResource(R.string.reset_title), stringResource(R.string.reset_done), onDone,
            icon = Icons.Outlined.VerifiedUser,
        ) {
            CpButton(stringResource(R.string.reset_back_to_login), onDone, Modifier.fillMaxWidth(), size = BtnSize.Lg)
        }
        return
    }

    AuthPage(
        stringResource(R.string.reset_title), stringResource(R.string.forgot_sent, ui.email), onBack,
        icon = Icons.Outlined.LockReset,
    ) {
        OtpCard(
            ui.code, vm::setCode, ui.codeError, ui.resendAt, resendEnabled = busy == null, onResend = vm::resend,
            debugCode = ui.debugCode,
        )
        CpCard(gap = CpSpacing.md) {
            SecretField(
                ui.typed, vm::setPwd, stringResource(R.string.reset_new_label), isError = ui.pwdError,
                supportingText = if (ui.pwdError) stringResource(R.string.err_weak_password) else null,
            )
            PasswordChecklist(ui.typed)
            SecretField(
                ui.confirm, vm::setConfirm, stringResource(R.string.auth_confirm_label), isError = ui.confirmError,
                supportingText = if (ui.confirmError) stringResource(R.string.err_passwords_mismatch) else null,
                imeAction = ImeAction.Done,
            )
        }
        CpButton(
            stringResource(R.string.reset_submit), vm::submit, Modifier.fillMaxWidth(), size = BtnSize.Lg,
            loading = busy == "reset",
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            // Back to the e-mail step to use another address.
            TextLink(stringResource(R.string.verify_change_email), onBack, enabled = busy == null)
        }
    }
}

// ───────────────────────────── 7. Optional profile photo (after the first sign-in) ─────────────────────────────

/** Shown by AppRoot once per new account; "تخطي" or saving both complete the step. */
@HiltViewModel
class ProfilePhotoViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    val userName: StateFlow<String> = auth.currentUser.map { it?.name.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    private val _uri = MutableStateFlow<String?>(null)
    val uri: StateFlow<String?> = _uri.asStateFlow()

    fun setUri(v: String) { _uri.value = v }

    fun save() {
        val u = _uri.value ?: return
        action("save") { auth.updateProfilePicture(u) }
    }

    fun skip() = action("skip") { auth.skipProfilePicture() }
}

@Composable
fun ProfilePhotoScreen(vm: ProfilePhotoViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val uri by vm.uri.collectAsStateWithLifecycle()
    val name by vm.userName.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) {
            // Keep read access after a restart (granted by the photo picker / documents UI; ignored otherwise).
            runCatching { context.contentResolver.takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.setUri(picked.toString())
        }
    }
    val pick: () -> Unit = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    FullScreenBox {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.xl, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                Text(
                    stringResource(R.string.avatar_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.avatar_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp),
                )
            }
            Box(
                Modifier.size(144.dp).clip(CircleShape).background(CpColors.SurfaceContainer)
                    .border(2.dp, CpColors.Primary.copy(alpha = 0.4f), CircleShape)
                    .clickable(role = Role.Button, onClick = pick),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    uri != null -> AsyncImage(
                        model = uri, contentDescription = stringResource(R.string.avatar_preview_cd),
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                    )
                    name.isNotBlank() -> Text(name.trim().take(1), style = CpTheme.type.displayLgMobile, color = CpColors.Primary)
                    else -> Icon(Icons.Outlined.Person, null, tint = CpColors.Primary, modifier = Modifier.size(64.dp))
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                if (uri == null) {
                    CpButton(
                        stringResource(R.string.avatar_pick), pick, Modifier.fillMaxWidth(), size = BtnSize.Lg,
                        icon = Icons.Outlined.AddAPhoto,
                    )
                } else {
                    CpButton(
                        stringResource(R.string.avatar_save), vm::save, Modifier.fillMaxWidth(), size = BtnSize.Lg,
                        loading = busy == "save",
                    )
                    CpButton(stringResource(R.string.avatar_change), pick, Modifier.fillMaxWidth(), style = BtnStyle.Muted)
                }
                CpButton(
                    stringResource(R.string.avatar_skip), vm::skip, Modifier.fillMaxWidth(), style = BtnStyle.Muted,
                    loading = busy == "skip",
                )
            }
        }
    }
}
