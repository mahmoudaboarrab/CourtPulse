package com.courtpulse.app.ui.dev

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppSettings
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.AdminRepository
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.DevRepository
import com.courtpulse.app.domain.OwnerApplication
import com.courtpulse.app.domain.User
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.common.surfaceLabel
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CodePill
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpSwitch
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.math.abs

/*
 * Hidden Dev Tools (long-press the Splash logo, or the debug row in Profile).
 * Everything here exists only because the backend is fake: switch user, move the app clock,
 * simulate network errors, act as the mock Admin, fire a test push, reset all data.
 */

data class DevUi(
    val users: List<User> = emptyList(),
    val me: User? = null,
    val settings: AppSettings = AppSettings(),
    val pending: List<OwnerApplication> = emptyList(),
    val offsetMs: Long = 0,
)

@HiltViewModel
class DevToolsViewModel @Inject constructor(
    private val dev: DevRepository,
    private val admin: AdminRepository,
    auth: AuthRepository,
    settings: SettingsStore,
    clock: AppClock,
) : CpViewModel() {
    val ui: StateFlow<DevUi> = combine(
        dev.observeUsers(), auth.currentUser, settings.settings, admin.observePending(), clock.offset,
    ) { users, me, s, pending, offset -> DevUi(users, me, s, pending, offset) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DevUi())

    fun switchUser(u: User) = action("user") {
        dev.switchUser(u.id)
        toast(R.string.dev_switched, u.name)
    }

    fun advance(ms: Long) = action("clock") {
        dev.advanceClock(ms)
        toast(R.string.dev_clock_moved)
    }

    fun jumpBeforeNext() = action("clock") {
        toast(if (dev.jumpToOneHourBeforeNextBooking()) R.string.dev_clock_moved else R.string.dev_no_booking)
    }

    fun jumpAfterStart() = action("clock") {
        toast(if (dev.jumpToThirtyMinAfterNextStart()) R.string.dev_clock_moved else R.string.dev_no_booking)
    }

    fun resetClock() = action("clock") {
        dev.resetClock()
        toast(R.string.dev_clock_reset_done)
    }

    fun setNetworkError(v: Boolean) = action("net") { dev.setSimulateNetworkError(v) }

    fun setAutoApprove(v: Boolean) = action("auto") { dev.setAutoApprove(v) }

    fun approve(id: Long) = action("app") {
        admin.approve(id)
        toast(R.string.dev_approved)
    }

    fun reject(id: Long, reason: String) = action("app") {
        admin.reject(id, reason.trim())
        toast(R.string.dev_rejected)
    }

    fun testNotification() = action("notif") {
        dev.sendTestNotification()
        toast(R.string.dev_notification_sent)
    }

    fun resetAll() = action("reset") {
        dev.resetAllData()
        toast(R.string.dev_reset_done)
    }
}

@Composable
fun DevToolsScreen(onBack: () -> Unit, vm: DevToolsViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    var rejectFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var reason by rememberSaveable { mutableStateOf("") }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val appNow = System.currentTimeMillis() + ui.offsetMs

    Column(Modifier.fillMaxSize().background(CpColors.Surface)) {
        ScreenHeader(stringResource(R.string.dev_tools), onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.lg).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.section),
        ) {
            Text(stringResource(R.string.dev_subtitle), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)

            // ── Users ──
            Section(stringResource(R.string.dev_section_user)) {
                Text(stringResource(R.string.dev_switch_hint), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                if (ui.me == null) {
                    Text(stringResource(R.string.dev_signed_out), style = CpTheme.type.labelMd, color = CpColors.Warning)
                }
                ui.users.forEach { u ->
                    val current = ui.me?.id == u.id
                    CpCard(
                        border = if (current) CpColors.Primary else CpColors.OutlineVariant,
                        container = if (current) CpColors.SurfaceContainerHigh else CpColors.SurfaceContainer,
                        padding = PaddingValues(CpSpacing.md),
                        gap = CpSpacing.xs,
                        onClick = if (current || busy != null) null else ({ vm.switchUser(u) }),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                            Text(u.name, style = CpTheme.type.titleMd, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
                            if (current) CpBadge(stringResource(R.string.dev_current), style = CpTheme.type.labelSm)
                        }
                        LtrText(u.email, CpTheme.type.monoSm, CpColors.OnSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                            if (!u.isOwner) CpBadge(stringResource(R.string.profile_badge_player), style = CpTheme.type.labelSm, content = CpColors.OnSurfaceVariant)
                            if (u.isOwner) CpBadge(stringResource(R.string.profile_badge_owner), style = CpTheme.type.labelSm)
                            if (u.isAdmin) CpBadge(stringResource(R.string.profile_badge_admin), style = CpTheme.type.labelSm, content = CpColors.Warning)
                            if (!u.isOwner && u.isBanned(appNow)) CpBadge(stringResource(R.string.dev_banned_badge), style = CpTheme.type.labelSm, content = CpColors.Error)
                        }
                    }
                }
                Text(stringResource(R.string.dev_otp_hint), style = CpTheme.type.bodySm, color = CpColors.Primary)
            }

            // ── Clock ──
            Section(stringResource(R.string.dev_section_clock)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.dev_clock_now), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                    Text(TimeUtils.dateTime(appNow, lang), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.dev_clock_offset), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                    CodePill(offsetLabel(ui.offsetMs), color = if (ui.offsetMs == 0L) CpColors.OnSurfaceVariant else CpColors.Warning)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    val clockBusy = busy != null
                    CpButton("+30m", { vm.advance(30 * TimeUtils.MINUTE_MS) }, style = BtnStyle.Secondary, size = BtnSize.Sm, enabled = !clockBusy)
                    CpButton("+1h", { vm.advance(TimeUtils.HOUR_MS) }, style = BtnStyle.Secondary, size = BtnSize.Sm, enabled = !clockBusy)
                    CpButton("+4h", { vm.advance(4 * TimeUtils.HOUR_MS) }, style = BtnStyle.Secondary, size = BtnSize.Sm, enabled = !clockBusy)
                    CpButton("+1d", { vm.advance(TimeUtils.DAY_MS) }, style = BtnStyle.Secondary, size = BtnSize.Sm, enabled = !clockBusy)
                }
                CpButton(
                    stringResource(R.string.dev_jump_before), vm::jumpBeforeNext, Modifier.fillMaxWidth(),
                    style = BtnStyle.Secondary, icon = Icons.Outlined.Schedule, iconTint = CpColors.Primary, loading = busy == "clock",
                )
                CpButton(
                    stringResource(R.string.dev_jump_after), vm::jumpAfterStart, Modifier.fillMaxWidth(),
                    style = BtnStyle.Secondary, icon = Icons.Outlined.Schedule, iconTint = CpColors.Warning, loading = busy == "clock",
                )
                CpButton(
                    stringResource(R.string.dev_reset_clock), vm::resetClock, Modifier.fillMaxWidth(),
                    style = BtnStyle.Muted, enabled = ui.offsetMs != 0L,
                )
            }

            // ── Network ──
            Section(stringResource(R.string.dev_section_network)) {
                SwitchRow(
                    stringResource(R.string.dev_network_error), stringResource(R.string.dev_network_error_body),
                    ui.settings.simulateNetworkError, vm::setNetworkError,
                )
            }

            // ── Mock admin ──
            Section(stringResource(R.string.dev_section_admin)) {
                SwitchRow(
                    stringResource(R.string.dev_auto_approve), stringResource(R.string.dev_auto_approve_body),
                    ui.settings.autoApprove, vm::setAutoApprove,
                )
                if (ui.pending.isEmpty()) {
                    Text(stringResource(R.string.dev_no_pending), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                }
                ui.pending.forEach { a ->
                    CpCard(padding = PaddingValues(CpSpacing.md), gap = CpSpacing.sm) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                            Text(a.courtName, style = CpTheme.type.titleMd, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
                            CodePill(a.requestNumber, color = CpColors.Warning, border = CpColors.Warning.copy(alpha = 0.4f))
                        }
                        Text(
                            stringResource(R.string.dev_applicant, a.applicantName, a.address),
                            style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                        )
                        Text(
                            surfaceLabel(a.surface) + " • " + priceLabel(a.pricePerHour) + " • " +
                                stringResource(R.string.dev_photos_count, a.photos.size),
                            style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                            CpButton(
                                stringResource(R.string.dev_approve), { vm.approve(a.id) }, Modifier.weight(1f),
                                size = BtnSize.Sm, icon = Icons.Outlined.CheckCircle, enabled = busy == null,
                            )
                            CpButton(
                                stringResource(R.string.dev_reject), { reason = ""; rejectFor = a.id }, Modifier.weight(1f),
                                style = BtnStyle.OutlineDanger, size = BtnSize.Sm, icon = Icons.Outlined.HighlightOff, enabled = busy == null,
                            )
                        }
                    }
                }
            }

            // ── Misc ──
            Section(stringResource(R.string.dev_section_misc)) {
                CpButton(
                    stringResource(R.string.dev_test_notification), vm::testNotification, Modifier.fillMaxWidth(),
                    style = BtnStyle.Secondary, icon = Icons.Outlined.NotificationsActive, iconTint = CpColors.Primary,
                    loading = busy == "notif",
                )
                CpButton(
                    stringResource(R.string.dev_reset_all), { confirmReset = true }, Modifier.fillMaxWidth(),
                    style = BtnStyle.Danger, icon = Icons.Outlined.DeleteForever, loading = busy == "reset",
                )
            }
        }
    }

    rejectFor?.let { id ->
        CpDialog(stringResource(R.string.dev_reject_title), onDismiss = { rejectFor = null }) {
            CpTextField(
                reason, { reason = it }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.dev_reject_placeholder), singleLine = false, minLines = 3,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                CpButton(stringResource(R.string.dev_cancel), { rejectFor = null }, Modifier.weight(1f), style = BtnStyle.Muted)
                CpButton(
                    stringResource(R.string.dev_reject), {
                        vm.reject(id, reason)
                        rejectFor = null
                    },
                    Modifier.weight(1f), style = BtnStyle.Danger, enabled = reason.isNotBlank(),
                )
            }
        }
    }

    if (confirmReset) {
        CpDialog(
            stringResource(R.string.dev_reset_confirm_title), onDismiss = { confirmReset = false },
            body = stringResource(R.string.dev_reset_confirm_body),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                CpButton(stringResource(R.string.dev_cancel), { confirmReset = false }, Modifier.weight(1f), style = BtnStyle.Muted)
                CpButton(
                    stringResource(R.string.dev_reset_all_short), {
                        confirmReset = false
                        vm.resetAll()
                    },
                    Modifier.weight(1f), style = BtnStyle.Danger,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
            androidx.compose.material3.Icon(
                Icons.Outlined.AdminPanelSettings, null, tint = CpColors.Primary,
            )
            Text(title, style = CpTheme.type.titleLg, color = CpColors.OnSurface)
        }
        content()
    }
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    CpCard(padding = PaddingValues(CpSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(title, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                Text(body, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
            CpSwitch(checked, onChange)
        }
    }
}

/** "+1d 02h 30m" / "0" */
private fun offsetLabel(ms: Long): String {
    if (ms == 0L) return "0"
    val sign = if (ms < 0) "-" else "+"
    var rest = abs(ms) / TimeUtils.MINUTE_MS
    val days = rest / (24 * 60)
    rest %= 24 * 60
    val hours = rest / 60
    val minutes = rest % 60
    return buildString {
        append(sign)
        if (days > 0) append(days).append("d ")
        append(hours.toString().padStart(2, '0')).append("h ")
        append(minutes.toString().padStart(2, '0')).append("m")
    }
}
