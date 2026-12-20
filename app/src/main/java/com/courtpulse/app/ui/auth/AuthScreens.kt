package com.courtpulse.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.courtpulse.app.R
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.AuthRules
import com.courtpulse.app.domain.PasswordRule
import com.courtpulse.app.domain.SignUpForm
import com.courtpulse.app.domain.UserRole
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.components.BackButton
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

// ───────────────────────────── Shared bits ─────────────────────────────

/** "عربي / EN" pill (Splash header). */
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

private const val PHONE_MAX = 14
private const val SECRET_MAX = 64

/** Egyptian mobile number (010 / 011 / 012 / 015). The account is identified by this number. */
@Composable
private fun PhoneField(
    value: String,
    onChange: (String) -> Unit,
    showError: Boolean,
    imeAction: ImeAction = ImeAction.Next,
) {
    CpTextField(
        value, { onChange(it.filter { c -> c.isDigit() || c == '+' }.take(PHONE_MAX)) }, Modifier.fillMaxWidth(),
        label = stringResource(R.string.login_phone_label), placeholder = "01012345678", ltr = true, mono = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = imeAction),
        isError = showError, supportingText = if (showError) stringResource(R.string.err_invalid_phone) else null,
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

/** Live checklist of the password rules (the backend only asks for the minimum length). */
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

/** One of the two account types at sign-up (player / court owner). */
@Composable
private fun RoleOption(selected: Boolean, title: String, body: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(CpShapes.lg)
            .background(if (selected) CpColors.Primary.copy(alpha = 0.12f) else CpColors.SurfaceContainerHigh)
            .border(1.dp, if (selected) CpColors.Primary else CpColors.OutlineVariant, CpShapes.lg)
            .clickable(role = Role.RadioButton, onClick = onClick).padding(CpSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Text(title, style = CpTheme.type.titleMd, color = if (selected) CpColors.Primary else CpColors.OnSurface)
        Text(body, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
    }
}

// ───────────────────────────── 1. Splash + Welcome ─────────────────────────────

@Composable
fun SplashScreen(onStart: () -> Unit, onToggleLanguage: () -> Unit) {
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
                Box(
                    Modifier.size(80.dp).clip(CpShapes.xl).background(CpColors.SurfaceContainer)
                        .border(1.dp, CpColors.Primary.copy(alpha = 0.4f), CpShapes.xl),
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

// ───────────────────────────── 3. Login (mobile number + password) ─────────────────────────────

data class LoginUi(
    val phone: String = "",
    val typed: String = "",
    val rememberMe: Boolean = true,
    /** Set by the first submit: from then on every field shows its error. */
    val submitted: Boolean = false,
) {
    val phoneValid: Boolean get() = AuthRules.isValidPhone(phone)
    val phoneError: Boolean get() = (submitted || phone.length >= 11) && !phoneValid
    val pwdError: Boolean get() = submitted && typed.isEmpty()
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(LoginUi())
    val ui: StateFlow<LoginUi> = _ui.asStateFlow()

    fun setPhone(v: String) = _ui.update { it.copy(phone = v) }
    fun setPwd(v: String) = _ui.update { it.copy(typed = v) }
    fun toggleRememberMe() = _ui.update { it.copy(rememberMe = !it.rememberMe) }

    fun signIn() {
        _ui.update { it.copy(submitted = true) }
        val s = _ui.value
        if (!s.phoneValid || s.typed.isEmpty()) return
        action("signin") {
            // The session switches AppRoot to the app by itself.
            auth.signIn(s.phone, s.typed, s.rememberMe)
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    vm: LoginViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    AuthPage(stringResource(R.string.login_title), stringResource(R.string.login_subtitle), onBack) {
        CpCard(gap = CpSpacing.md) {
            PhoneField(ui.phone, vm::setPhone, ui.phoneError)
            SecretField(
                ui.typed, vm::setPwd, stringResource(R.string.auth_pwd_label), isError = ui.pwdError,
                supportingText = if (ui.pwdError) stringResource(R.string.err_pwd_required) else null,
                imeAction = ImeAction.Done,
            )
            CheckRow(ui.rememberMe, vm::toggleRememberMe, stringResource(R.string.login_remember))
            CpButton(
                stringResource(R.string.login_submit), vm::signIn, Modifier.fillMaxWidth(),
                size = BtnSize.Lg, loading = busy == "signin",
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.login_no_account), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
            TextLink(stringResource(R.string.login_sign_up_now), onSignUp)
        }
    }
}

// ───────────────────────────── 4. Sign up (name, mobile, password, account type) ─────────────────────────────

data class SignUpUi(
    val name: String = "",
    val phone: String = "",
    val typed: String = "",
    val confirm: String = "",
    val role: UserRole = UserRole.PLAYER,
    val agreed: Boolean = false,
    val submitted: Boolean = false,
) {
    val phoneValid: Boolean get() = AuthRules.isValidPhone(phone)
    val nameError: Boolean get() = submitted && name.isBlank()
    val phoneError: Boolean get() = (submitted || phone.length >= 11) && !phoneValid
    val pwdError: Boolean get() = submitted && !AuthRules.isStrongPassword(typed)
    val confirmError: Boolean get() = (submitted || confirm.isNotEmpty()) && confirm != typed
    val termsError: Boolean get() = submitted && !agreed
    val valid: Boolean get() = name.isNotBlank() && phoneValid && AuthRules.isStrongPassword(typed) && confirm == typed && agreed
}

@HiltViewModel
class SignUpViewModel @Inject constructor(private val auth: AuthRepository) : CpViewModel() {
    private val _ui = MutableStateFlow(SignUpUi())
    val ui: StateFlow<SignUpUi> = _ui.asStateFlow()

    fun setName(v: String) = _ui.update { it.copy(name = v.take(AuthRules.MAX_NAME_LENGTH)) }
    fun setPhone(v: String) = _ui.update { it.copy(phone = v) }
    fun setPwd(v: String) = _ui.update { it.copy(typed = v) }
    fun setConfirm(v: String) = _ui.update { it.copy(confirm = v) }
    fun setRole(v: UserRole) = _ui.update { it.copy(role = v) }
    fun toggleAgreed() = _ui.update { it.copy(agreed = !it.agreed) }

    fun submit() {
        _ui.update { it.copy(submitted = true) }
        val s = _ui.value
        if (!s.valid) return
        action("signup") {
            // The account is created and signed in at once: the session switches AppRoot to the app.
            auth.signUp(SignUpForm(s.name.trim(), s.phone, s.typed, s.confirm, s.role))
        }
    }
}

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onTerms: () -> Unit,
    vm: SignUpViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    AuthPage(stringResource(R.string.signup_title), stringResource(R.string.signup_subtitle), onBack) {
        CpCard(gap = CpSpacing.md) {
            Text(stringResource(R.string.signup_role_label), style = CpTheme.type.labelMd, color = CpColors.OnSurface)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                RoleOption(
                    ui.role == UserRole.PLAYER, stringResource(R.string.role_player), stringResource(R.string.role_player_desc),
                    { vm.setRole(UserRole.PLAYER) }, Modifier.weight(1f),
                )
                RoleOption(
                    ui.role == UserRole.OWNER, stringResource(R.string.role_owner), stringResource(R.string.role_owner_desc),
                    { vm.setRole(UserRole.OWNER) }, Modifier.weight(1f),
                )
            }
            Text(stringResource(R.string.signup_role_note), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            CpTextField(
                ui.name, vm::setName, Modifier.fillMaxWidth(),
                label = stringResource(R.string.signup_name_label), placeholder = stringResource(R.string.signup_name_ph),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                isError = ui.nameError, supportingText = if (ui.nameError) stringResource(R.string.err_name_required) else null,
            )
            PhoneField(ui.phone, vm::setPhone, ui.phoneError)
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
