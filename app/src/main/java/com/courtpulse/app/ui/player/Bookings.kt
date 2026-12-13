package com.courtpulse.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.R
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.CancelOutcome
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.LogEntry
import com.courtpulse.app.domain.NoShowRepository
import com.courtpulse.app.domain.RatingRepository
import com.courtpulse.app.domain.ReportStatus
import com.courtpulse.app.domain.User
import com.courtpulse.app.ui.BookingSuccessRoute
import com.courtpulse.app.ui.ObjectionRoute
import com.courtpulse.app.ui.RateRoute
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Intents
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.Loader
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.LocalNow
import com.courtpulse.app.ui.common.bookingShareText
import com.courtpulse.app.ui.common.bookingWhen
import com.courtpulse.app.ui.common.map
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CodePill
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpIconButton
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.EmptyState
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.InfoCell
import com.courtpulse.app.ui.components.InfoGrid
import com.courtpulse.app.ui.components.LoadingState
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.components.SegmentedTabs
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.StarRating
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import com.courtpulse.app.domain.NoShowReport

// ───────────────────────────── Shared bits ─────────────────────────────

@Composable
fun BookingStatusBadge(status: BookingStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        BookingStatus.CONFIRMED -> stringResource(R.string.status_confirmed) to CpColors.Primary
        BookingStatus.ATTENDED -> stringResource(R.string.status_attended) to CpColors.Primary
        BookingStatus.CANCELLED -> stringResource(R.string.status_cancelled) to CpColors.OnSurfaceVariant
        BookingStatus.NO_SHOW -> stringResource(R.string.status_no_show) to CpColors.Error
    }
    CpBadge(label, modifier, container = color.copy(alpha = 0.12f), content = color, border = color.copy(alpha = 0.4f), style = CpTheme.type.labelSm)
}

@Composable
fun ReportBadge(b: Booking) {
    val r = b.report ?: return
    val (label, color) = when (r.status) {
        ReportStatus.ACTIVE -> stringResource(R.string.report_badge, r.strikeNumber, TimeUtils.MAX_STRIKES) to CpColors.Error
        ReportStatus.OBJECTION_PENDING -> stringResource(R.string.objection_pending_badge) to CpColors.Warning
        ReportStatus.OBJECTION_REJECTED -> stringResource(R.string.objection_rejected_badge) to CpColors.Error
        ReportStatus.CANCELLED -> stringResource(R.string.objection_accepted_badge) to CpColors.Primary
    }
    CpBadge(label, container = color.copy(alpha = 0.12f), content = color, border = color.copy(alpha = 0.4f), style = CpTheme.type.labelSm)
}

/** Event-log type → readable label (unknown types fall back to the raw value). */
@Composable
fun logLabel(type: String): String {
    val t = type.uppercase()
    return when {
        t.contains("REJECT") -> stringResource(R.string.log_rejected)
        t.contains("ACCEPT") -> stringResource(R.string.log_accepted)
        t.contains("OBJECT") -> stringResource(R.string.log_objection)
        t.contains("UNBAN") -> stringResource(R.string.log_unbanned)
        t.contains("BAN") -> stringResource(R.string.log_banned)
        t.contains("REPORT") || t.contains("NO_SHOW") -> stringResource(R.string.log_reported)
        t.contains("ARRIV") || t.contains("HERE") -> stringResource(R.string.log_arrived)
        t.contains("ATTEND") || t.contains("PAYMENT") -> stringResource(R.string.log_attended)
        t.contains("CANCEL") -> stringResource(R.string.log_cancelled)
        t.contains("BOOK") -> stringResource(R.string.log_booked)
        else -> type
    }
}

@Composable
fun EventLogCard(log: List<LogEntry>) {
    if (log.isEmpty()) return
    val lang = LocalAppLanguage.current
    CpCard(gap = CpSpacing.sm) {
        Text(stringResource(R.string.log_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
        log.sortedBy { it.at }.forEach { e ->
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CpShapes.full).background(CpColors.Primary))
                Column(Modifier.weight(1f)) {
                    Text(logLabel(e.type), style = CpTheme.type.labelLg, color = CpColors.OnSurface)
                    if (!e.details.isNullOrBlank() && e.details.any { !it.isDigit() }) {
                        Text(e.details, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    }
                }
                LtrText(TimeUtils.dateTime(e.at, lang), CpTheme.type.monoSm.copy(fontSize = CpTheme.type.bodySm.fontSize), CpColors.OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, ltr: Boolean = false, valueColor: Color = CpColors.OnSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
        if (ltr) LtrText(value, CpTheme.type.monoSm, valueColor) else Text(value, style = CpTheme.type.labelLg, color = valueColor)
    }
}

// ───────────────────────────── 7. Booking success ─────────────────────────────

@HiltViewModel
class BookingSuccessViewModel @Inject constructor(
    savedState: SavedStateHandle,
    bookings: BookingRepository,
    private val files: com.courtpulse.app.data.storage.SharedFilesRepository,
) : CpViewModel() {
    private val bookingId = savedState.toRoute<BookingSuccessRoute>().bookingId
    val booking: StateFlow<Booking?> = bookings.observeBooking(bookingId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun copied() = toast(R.string.copied)
    fun whatsappMissing() = toast(R.string.whatsapp_fallback)

    /** Android 8-10 only: the old storage permission must be asked first. */
    fun needsImagePermission() = files.needsPermission(com.courtpulse.app.domain.SharedKind.RECEIPT_IMAGE)

    /** Receipt PNG -> Download/CourtPulse (shared storage: survives "Clear data" and uninstall). */
    fun saveReceipt() {
        val b = booking.value ?: return
        action("receipt") {
            val o = files.saveReceipt(b)
            toast(o.messageRes(R.string.files_result_saved), o.count)
        }
    }

    fun permissionDenied() = toast(R.string.files_result_permission)
}

@Composable
fun BookingSuccessScreen(onClose: () -> Unit, onMyBookings: () -> Unit, vm: BookingSuccessViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val booking by vm.booking.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val receiptPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) vm.saveReceipt() else vm.permissionDenied() }
    FullScreenBox {
        val b = booking
        if (b == null) {
            LoadingState(Modifier.align(Alignment.Center))
            return@FullScreenBox
        }
        val share = bookingShareText(b)
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(CpSpacing.page), horizontalArrangement = Arrangement.End) {
                CpIconButton(Icons.Outlined.Close, stringResource(R.string.action_close), onClose)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = CpSpacing.page),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
            ) {
                IconTile(
                    Icons.Outlined.CheckCircle, CpColors.Primary, size = 88.dp, iconSize = 48.dp,
                    border = CpColors.Primary.copy(alpha = 0.4f),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.success_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.success_subtitle), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                }
                // Huge code card
                CpCard(
                    border = CpColors.Primary.copy(alpha = 0.4f), horizontalAlignment = Alignment.CenterHorizontally,
                    padding = PaddingValues(CpSpacing.xl),
                ) {
                    Text(stringResource(R.string.success_code_label), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                    LtrText(b.code, CpTheme.type.monoDisplay, CpColors.Primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                        CpButton(
                            stringResource(R.string.action_copy),
                            { Intents.copy(context, "CourtPulse", b.code); vm.copied() },
                            Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.ContentCopy,
                            iconTint = CpColors.Primary,
                        )
                        CpButton(
                            stringResource(R.string.action_whatsapp),
                            { if (!Intents.shareWhatsApp(context, share)) vm.whatsappMissing() },
                            Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.AutoMirrored.Outlined.Chat,
                            iconTint = CpColors.Primary,
                        )
                    }
                    CpButton(
                        stringResource(R.string.success_save_receipt),
                        {
                            if (vm.needsImagePermission()) {
                                receiptPermission.launch(com.courtpulse.app.data.storage.SharedStorage.LEGACY_PERMISSION)
                            } else {
                                vm.saveReceipt()
                            }
                        },
                        Modifier.fillMaxWidth(), style = BtnStyle.Secondary, size = BtnSize.Sm,
                        icon = Icons.Outlined.Download, iconTint = CpColors.Primary,
                    )
                }
                CpCard(gap = CpSpacing.md) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                        CourtImage(b.court.photos.firstOrNull(), null, Modifier.size(56.dp).clip(CpShapes.md))
                        Column(Modifier.weight(1f)) {
                            Text(b.court.displayName(lang), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                            Text(b.court.displayAddress(lang), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, maxLines = 2)
                        }
                    }
                    HDivider()
                    DetailRow(stringResource(R.string.label_day), TimeUtils.fullDay(b.date, lang))
                    DetailRow(stringResource(R.string.label_time), b.timeRange, ltr = true)
                    DetailRow(stringResource(R.string.label_price), priceLabel(b.price), valueColor = CpColors.Primary)
                    DetailRow(stringResource(R.string.label_payment), stringResource(R.string.payment_cash))
                    CpButton(
                        stringResource(R.string.court_open_maps), { Intents.openMaps(context, b.court.lat, b.court.lng) },
                        Modifier.fillMaxWidth(), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.Map,
                        iconTint = CpColors.Primary,
                    )
                }
                Text(stringResource(R.string.policy_cancel_body_court), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
            }
            BottomBar {
                CpButton(stringResource(R.string.success_my_bookings), onMyBookings, Modifier.weight(1f))
            }
        }
    }
}

// ───────────────────────────── 8. My bookings ─────────────────────────────

@HiltViewModel
class MyBookingsViewModel @Inject constructor(
    private val bookings: BookingRepository,
    courts: CourtRepository,
) : CpViewModel() {
    private val loader = Loader(viewModelScope) { courts.refresh() }
    val ui: StateFlow<Load<List<Booking>>> = combine(loader.state, bookings.observeMyBookings()) { load, list -> load.map { list } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun retry() = loader.reload()

    fun cancel(id: Long) = action("cancel:$id") {
        val outcome = bookings.cancel(id)
        toast(if (outcome == CancelOutcome.FREE) R.string.cancelled_free else R.string.cancelled_late)
    }

    fun imHere(id: Long) = action("here:$id") {
        bookings.imHere(id)
        toast(R.string.im_here_sent)
    }

    fun whatsappMissing() = toast(R.string.whatsapp_fallback)
}

@Composable
fun MyBookingsScreen(
    onRate: (Long) -> Unit,
    onObjection: (Long) -> Unit,
    onCourt: (Long) -> Unit,
    onExplore: () -> Unit,
    vm: MyBookingsViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val now = LocalNow.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var cancelTarget by remember { mutableStateOf<Booking?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().background(CpColors.Surface),
        contentPadding = PaddingValues(bottom = CpSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CpSpacing.md),
    ) {
        item { TabHeader(stringResource(R.string.tab_bookings)) }
        item {
            SegmentedTabs(
                listOf(stringResource(R.string.bookings_tab_current), stringResource(R.string.bookings_tab_past)),
                tab, { tab = it }, Modifier.padding(horizontal = CpSpacing.page),
            )
        }
        when (val load = ui) {
            Load.Loading -> items(3) { Skeleton(Modifier.padding(horizontal = CpSpacing.page).fillMaxWidth().height(150.dp)) }
            Load.Failed -> item { ErrorState(vm::retry) }
            is Load.Ready -> {
                val current = load.value.filter { it.isUpcoming(now) }.sortedBy { it.startAt }
                val past = load.value.filterNot { it.isUpcoming(now) }.sortedByDescending { it.startAt }
                val list = if (tab == 0) current else past
                if (list.isEmpty()) {
                    item {
                        EmptyState(
                            Icons.Outlined.CalendarMonth,
                            stringResource(if (tab == 0) R.string.bookings_empty_current_title else R.string.bookings_empty_past_title),
                            stringResource(R.string.bookings_empty_body),
                        ) { CpButton(stringResource(R.string.action_explore), onExplore, size = BtnSize.Sm) }
                    }
                } else {
                    items(list, key = { it.id }) { b ->
                        BookingCard(
                            b, now, busy, Modifier.padding(horizontal = CpSpacing.page),
                            onImHere = { vm.imHere(b.id) },
                            onCancel = { cancelTarget = b },
                            onRate = { onRate(b.id) },
                            onObjection = { onObjection(b.id) },
                            onCourt = { onCourt(b.court.id) },
                            onWhatsappMissing = vm::whatsappMissing,
                        )
                    }
                }
            }
        }
    }

    cancelTarget?.let { b ->
        val free = b.canCancelFree(now)
        CpDialog(
            stringResource(R.string.cancel_title), { cancelTarget = null },
            body = stringResource(if (free) R.string.cancel_free_body else R.string.cancel_late_body),
        ) {
            CpButton(
                stringResource(R.string.cancel_confirm), { vm.cancel(b.id); cancelTarget = null }, Modifier.fillMaxWidth(),
                style = if (free) BtnStyle.OutlineDanger else BtnStyle.Danger,
            )
            CpButton(stringResource(R.string.action_keep), { cancelTarget = null }, Modifier.fillMaxWidth(), style = BtnStyle.Secondary)
        }
    }
}

@Composable
private fun BookingCard(
    b: Booking,
    now: Long,
    busy: String?,
    modifier: Modifier,
    onImHere: () -> Unit,
    onCancel: () -> Unit,
    onRate: () -> Unit,
    onObjection: () -> Unit,
    onCourt: () -> Unit,
    onWhatsappMissing: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val share = bookingShareText(b)
    val upcoming = b.isUpcoming(now)
    CpCard(modifier, onClick = onCourt) {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            CourtImage(b.court.photos.firstOrNull(), null, Modifier.size(56.dp).clip(CpShapes.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(b.court.displayName(lang), style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(bookingWhen(b), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
            BookingStatusBadge(b.status)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            CodePill(b.code, hash = true)
            Text(stringResource(R.string.price_cash, priceLabel(b.price)), style = CpTheme.type.labelLg, color = CpColors.Primary)
        }
        if (upcoming) {
            if (b.arrivedAt == null) {
                CpButton(
                    stringResource(R.string.action_im_here), onImHere, Modifier.fillMaxWidth(),
                    icon = Icons.Outlined.HowToReg, loading = busy == "here:${b.id}",
                )
            } else {
                CpBadge(
                    stringResource(R.string.arrived_at, TimeUtils.clockLabel(b.arrivedAt)), icon = Icons.Outlined.HowToReg,
                    container = CpColors.Primary.copy(alpha = 0.12f), border = CpColors.Primary.copy(alpha = 0.4f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                CpButton(
                    stringResource(R.string.action_share), { if (!Intents.shareWhatsApp(context, share)) onWhatsappMissing() },
                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.AutoMirrored.Outlined.Chat, iconTint = CpColors.Primary,
                )
                CpButton(
                    stringResource(R.string.action_maps), { Intents.openMaps(context, b.court.lat, b.court.lng) },
                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.Map, iconTint = CpColors.Primary,
                )
                CpButton(
                    stringResource(R.string.action_cancel), onCancel, Modifier.weight(1f), style = BtnStyle.OutlineDanger,
                    size = BtnSize.Sm, loading = busy == "cancel:${b.id}",
                )
            }
        } else {
            if (b.report != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    ReportBadge(b)
                    Box(Modifier.weight(1f))
                    if (b.report.status == ReportStatus.ACTIVE && !b.report.isLateCancellation) {
                        CpButton(stringResource(R.string.action_object), onObjection, style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.Gavel, iconTint = CpColors.Warning)
                    } else {
                        CpButton(stringResource(R.string.action_details), onObjection, style = BtnStyle.Muted, size = BtnSize.Sm)
                    }
                }
            }
            when {
                b.canRate() -> CpButton(stringResource(R.string.action_rate), onRate, Modifier.fillMaxWidth(), icon = Icons.Outlined.StarRate)
                b.rating != null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.rated_label), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                    StarRating(b.rating.stars, null, size = 18.dp, gap = 2.dp)
                }
            }
        }
    }
}

// ───────────────────────────── 9. Rate court ─────────────────────────────

@HiltViewModel
class RateViewModel @Inject constructor(
    savedState: SavedStateHandle,
    bookings: BookingRepository,
    private val ratings: RatingRepository,
) : CpViewModel() {
    private val bookingId = savedState.toRoute<RateRoute>().bookingId
    val booking: StateFlow<Booking?> = bookings.observeBooking(bookingId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _done = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val done: SharedFlow<Unit> = _done.asSharedFlow()

    fun submit(stars: Int, comment: String) = action("rate") {
        ratings.rate(bookingId, stars, comment.trim().ifBlank { null })
        toast(R.string.rate_thanks)
        _done.emit(Unit)
    }
}

@Composable
fun RateScreen(onBack: () -> Unit, vm: RateViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val booking by vm.booking.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    var stars by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(vm) { vm.done.collect { onBack() } }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.rate_title), onBack)
            val b = booking
            if (b == null) {
                LoadingState()
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CourtImage(b.court.photos.firstOrNull(), null, Modifier.fillMaxWidth().height(160.dp).clip(CpShapes.lg))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                    Text(b.court.displayName(lang), style = CpTheme.type.headlineMd, color = CpColors.OnSurface, textAlign = TextAlign.Center)
                    Text(bookingWhen(b), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                }
                when {
                    b.rating != null -> CpCard(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.err_already_rated), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                        StarRating(b.rating.stars, null, size = 32.dp)
                        b.rating.comment?.let { Text(it, style = CpTheme.type.bodyMd, color = CpColors.OnSurface, textAlign = TextAlign.Center) }
                    }
                    !b.canRate() -> CpCard(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = CpColors.Warning)
                        Text(stringResource(R.string.rate_locked), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    else -> {
                        Text(stringResource(R.string.rate_question), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                        StarRating(stars, { stars = it })
                        CpTextField(
                            comment, { comment = it.take(300) }, Modifier.fillMaxWidth(),
                            label = stringResource(R.string.rate_comment_label),
                            placeholder = stringResource(R.string.rate_comment_placeholder),
                            singleLine = false, minLines = 4,
                        )
                    }
                }
            }
            if (b.canRate()) {
                BottomBar {
                    CpButton(
                        stringResource(R.string.rate_submit), { vm.submit(stars, comment) }, Modifier.weight(1f),
                        enabled = stars > 0, loading = busy == "rate",
                    )
                }
            }
        }
    }
}

// ───────────────────────────── 10. Player objection ─────────────────────────────

@HiltViewModel
class ObjectionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    bookings: BookingRepository,
    private val noShows: NoShowRepository,
) : CpViewModel() {
    private val bookingId = savedState.toRoute<ObjectionRoute>().bookingId
    val booking: StateFlow<Booking?> = bookings.observeBooking(bookingId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val log: StateFlow<List<LogEntry>> = noShows.observeLog(bookingId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun submit(note: String) = action("object") {
        noShows.submitObjection(bookingId, note.trim().ifBlank { null })
        toast(R.string.objection_sent)
    }
}

@Composable
fun ObjectionScreen(onBack: () -> Unit, vm: ObjectionViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val booking by vm.booking.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    var note by rememberSaveable { mutableStateOf("") }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.objection_title), onBack)
            val b = booking
            val r = b?.report
            if (b == null) {
                LoadingState()
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                // Warning card
                CpCard(border = CpColors.Warning.copy(alpha = 0.4f), container = CpColors.Warning.copy(alpha = 0.08f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.WarningAmber, CpColors.Warning)
                        Text(stringResource(R.string.objection_warning_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
                        if (r != null) {
                            CpBadge(
                                stringResource(R.string.objection_strike_chip, r.strikeNumber, TimeUtils.MAX_STRIKES),
                                container = CpColors.Warning.copy(alpha = 0.15f), content = CpColors.Warning,
                                border = CpColors.Warning.copy(alpha = 0.4f), style = CpTheme.type.labelSm,
                            )
                        }
                    }
                    Text(stringResource(R.string.objection_warning_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                    r?.note?.let {
                        InfoCell(
                            stringResource(R.string.owner_note_label),
                            if (it == NoShowReport.LATE_CANCEL_NOTE) stringResource(R.string.report_note_late_cancel) else it,
                        )
                    }
                }
                // Booking details
                CpCard {
                    Text(stringResource(R.string.objection_details), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                    Text(b.court.displayName(lang), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                    InfoGrid(
                        listOf(
                            { m -> InfoCell(stringResource(R.string.label_code), "#" + b.code, m, valueStyle = CpTheme.type.monoSm, valueColor = CpColors.Primary) },
                            { m -> InfoCell(stringResource(R.string.label_date), TimeUtils.dayMonthYear(b.date, lang), m) },
                            { m -> InfoCell(stringResource(R.string.label_time), b.timeRange, m, valueStyle = CpTheme.type.monoSm) },
                            { m -> InfoCell(stringResource(R.string.label_price), priceLabel(b.price), m) },
                        ),
                    )
                }
                when (r?.status) {
                    ReportStatus.ACTIVE -> if (r.isLateCancellation) {
                        StatusNote(stringResource(R.string.objection_late_cancel_info), CpColors.OnSurfaceVariant)
                    } else CpTextField(
                        note, { note = it.take(300) }, Modifier.fillMaxWidth(),
                        label = stringResource(R.string.objection_note_label),
                        placeholder = stringResource(R.string.objection_note_placeholder),
                        singleLine = false, minLines = 3,
                    )
                    ReportStatus.OBJECTION_PENDING -> StatusNote(stringResource(R.string.objection_status_pending), CpColors.Warning)
                    ReportStatus.OBJECTION_REJECTED -> StatusNote(stringResource(R.string.objection_status_rejected), CpColors.Error)
                    ReportStatus.CANCELLED -> StatusNote(stringResource(R.string.objection_status_accepted), CpColors.Primary)
                    null -> StatusNote(stringResource(R.string.err_invalid_state), CpColors.OnSurfaceVariant)
                }
                r?.objectionNote?.let { InfoCell(stringResource(R.string.objection_note_label), it) }
                EventLogCard(log)
            }
            if (r?.status == ReportStatus.ACTIVE && !r.isLateCancellation) {
                BottomBar {
                    CpButton(
                        stringResource(R.string.objection_submit), { vm.submit(note) }, Modifier.weight(1f),
                        icon = Icons.Outlined.HowToReg, loading = busy == "object",
                    )
                }
            }
        }
    }
}

@Composable
fun StatusNote(text: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(CpShapes.md).background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.4f), CpShapes.md).padding(CpSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CpShapes.full).background(color))
        Text(text, style = CpTheme.type.bodyMd, color = CpColors.OnSurface)
    }
}

// ───────────────────────────── 11. Banned account ─────────────────────────────

data class BannedUi(val user: User? = null, val reports: List<Booking> = emptyList(), val strikes: Int = 0)

@HiltViewModel
class BannedViewModel @Inject constructor(
    auth: AuthRepository,
    bookings: BookingRepository,
    noShows: NoShowRepository,
) : CpViewModel() {
    val ui: StateFlow<BannedUi> = combine(auth.currentUser, bookings.observeMyBookings(), noShows.observeMyStrikes()) { u, list, s ->
        BannedUi(u, list.filter { it.report != null }.sortedByDescending { it.startAt }, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BannedUi())
}

@Composable
fun BannedScreen(
    onObjection: (Long) -> Unit,
    onTerms: () -> Unit,
    onLogout: () -> Unit,
    onDevTools: () -> Unit,
    vm: BannedViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    FullScreenBox {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
                .padding(horizontal = CpSpacing.page, vertical = CpSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
        ) {
            IconTile(Icons.Outlined.Block, CpColors.Error, size = 88.dp, iconSize = 48.dp, border = CpColors.Error.copy(alpha = 0.4f))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                Text(stringResource(R.string.banned_title), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface, textAlign = TextAlign.Center)
                val until = ui.user?.bannedUntil?.let { TimeUtils.dayMonthYear(TimeUtils.today(it), lang) } ?: "–"
                Text(stringResource(R.string.banned_body, until), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
            }
            CpCard(border = CpColors.Error.copy(alpha = 0.4f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.banned_strikes), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                LtrText("${ui.strikes}/${TimeUtils.MAX_STRIKES}", CpTheme.type.monoStat, CpColors.Error)
            }
            if (ui.reports.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.banned_reports), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                    Text(stringResource(R.string.banned_object_hint), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    ui.reports.forEach { b ->
                        CpCard(gap = CpSpacing.sm, onClick = { onObjection(b.id) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                Column(Modifier.weight(1f)) {
                                    Text(b.court.displayName(lang), style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1)
                                    Text(bookingWhen(b), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                                }
                                ReportBadge(b)
                            }
                            if (b.report?.status == ReportStatus.ACTIVE && !b.report.isLateCancellation) {
                                CpButton(
                                    stringResource(R.string.objection_submit), { onObjection(b.id) }, Modifier.fillMaxWidth(),
                                    style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.HowToReg, iconTint = CpColors.Primary,
                                )
                            }
                        }
                    }
                }
            }
            CpButton(stringResource(R.string.action_terms), onTerms, Modifier.fillMaxWidth(), style = BtnStyle.Secondary)
            CpButton(
                stringResource(R.string.action_logout), onLogout, Modifier.fillMaxWidth(), style = BtnStyle.OutlineDanger,
                icon = Icons.AutoMirrored.Outlined.Logout,
            )
            if (BuildConfig.DEBUG) {
                CpButton(stringResource(R.string.dev_tools), onDevTools, style = BtnStyle.Muted, size = BtnSize.Sm)
            }
        }
    }
}
