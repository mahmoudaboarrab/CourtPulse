package com.courtpulse.app.ui.player

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.navigation.toRoute
import com.courtpulse.app.R
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.ui.BookingSuccessRoute
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Intents
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.LocalNow
import com.courtpulse.app.ui.common.bookingShareText
import com.courtpulse.app.ui.common.bookingWhen
import com.courtpulse.app.ui.common.cancellationPolicyLabel
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpIconButton
import com.courtpulse.app.ui.components.EmptyState
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.LoadingState
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.SegmentedTabs
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

// ───────────────────────────── Shared bits ─────────────────────────────

/** Status chip. Also used by the owner's bookings list. */
@Composable
fun BookingStatusBadge(status: BookingStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        BookingStatus.PENDING -> stringResource(R.string.status_pending) to CpColors.Warning
        BookingStatus.CONFIRMED -> stringResource(R.string.status_confirmed) to CpColors.Primary
        BookingStatus.COMPLETED -> stringResource(R.string.status_attended) to CpColors.Primary
        BookingStatus.CANCELLED -> stringResource(R.string.status_cancelled) to CpColors.OnSurfaceVariant
        BookingStatus.EXPIRED -> stringResource(R.string.status_expired) to CpColors.OnSurfaceVariant
    }
    CpBadge(label, modifier, container = color.copy(alpha = 0.12f), content = color, border = color.copy(alpha = 0.4f), style = CpTheme.type.labelSm)
}

@Composable
private fun DetailRow(label: String, value: String, ltr: Boolean = false, valueColor: Color = CpColors.OnSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
        if (ltr) LtrText(value, CpTheme.type.monoSm, valueColor) else Text(value, style = CpTheme.type.labelLg, color = valueColor)
    }
}

/** Opens the map on the court address (a booking carries the address only, not the coordinates). */
private fun openBookingMap(context: android.content.Context, b: Booking) {
    val address = b.court.address?.takeIf { it.isNotBlank() } ?: b.court.name
    Intents.openMapsSearch(context, address)
}

// ───────────────────────────── 7. Booking success ─────────────────────────────

@HiltViewModel
class BookingSuccessViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val bookings: BookingRepository,
) : CpViewModel() {
    private val bookingId = savedState.toRoute<BookingSuccessRoute>().bookingId
    private val _booking = MutableStateFlow<Load<Booking>>(Load.Loading)
    val booking: StateFlow<Load<Booking>> = _booking.asStateFlow()

    init {
        reload()
    }

    private fun reload() {
        load(_booking) { bookings.booking(bookingId) }
    }

    fun retry() = reload()

    fun whatsappMissing() = toast(R.string.whatsapp_fallback)
}

@Composable
fun BookingSuccessScreen(onClose: () -> Unit, onMyBookings: () -> Unit, vm: BookingSuccessViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val booking by vm.booking.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(CpSpacing.page), horizontalArrangement = Arrangement.End) {
                CpIconButton(Icons.Outlined.Close, stringResource(R.string.action_close), onClose)
            }
            when (val load = booking) {
                Load.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { LoadingState() }
                is Load.Failed -> ErrorState(load.code, vm::retry, Modifier.weight(1f))
                is Load.Ready -> {
                    val b = load.value
                    val share = bookingShareText(b)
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
                            BookingStatusBadge(b.status)
                            // Unpaid bookings are released by the server when this time passes.
                            val holdUntil = b.expiresAt
                            if (b.status == BookingStatus.PENDING && holdUntil != null) {
                                Text(
                                    stringResource(R.string.pending_until, TimeUtils.clockLabel(holdUntil)),
                                    style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center,
                                )
                            }
                        }
                        CpCard(gap = CpSpacing.md) {
                            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                                CourtImage(b.court.coverUrl, null, Modifier.size(56.dp).clip(CpShapes.md))
                                Column(Modifier.weight(1f)) {
                                    Text(b.court.name, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                                    b.court.address?.let {
                                        Text(it, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, maxLines = 2)
                                    }
                                }
                            }
                            HDivider()
                            DetailRow(stringResource(R.string.label_day), TimeUtils.fullDay(b.date, lang))
                            DetailRow(stringResource(R.string.label_time), b.timeRange, ltr = true)
                            DetailRow(stringResource(R.string.label_price), priceLabel(b.price), valueColor = CpColors.Primary)
                            DetailRow(stringResource(R.string.label_payment), stringResource(R.string.payment_cash))
                            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                CpButton(
                                    stringResource(R.string.action_whatsapp),
                                    { if (!Intents.shareWhatsApp(context, share)) vm.whatsappMissing() },
                                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm,
                                    icon = Icons.AutoMirrored.Outlined.Chat, iconTint = CpColors.Primary,
                                )
                                CpButton(
                                    stringResource(R.string.court_open_maps), { openBookingMap(context, b) },
                                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm,
                                    icon = Icons.Outlined.Map, iconTint = CpColors.Primary,
                                )
                            }
                        }
                        Text(cancellationPolicyLabel(), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    BottomBar {
                        CpButton(stringResource(R.string.success_my_bookings), onMyBookings, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ───────────────────────────── 8. My bookings ─────────────────────────────

@HiltViewModel
class MyBookingsViewModel @Inject constructor(
    private val bookings: BookingRepository,
) : CpViewModel() {
    private val _ui = MutableStateFlow<Load<List<Booking>>>(Load.Loading)
    val ui: StateFlow<Load<List<Booking>>> = _ui.asStateFlow()

    init {
        reload()
    }

    private fun reload() {
        load(_ui) { bookings.myBookings() }
    }

    fun retry() = reload()

    /** The server decides whether the cancellation is allowed (errors come back as clear messages). */
    fun cancel(id: Long) = action("cancel:$id") {
        bookings.cancel(id)
        toast(R.string.booking_cancelled)
        try {
            _ui.value = Load.Ready(bookings.myBookings())
        } catch (_: CpException) {
            reload()
        }
    }

    fun whatsappMissing() = toast(R.string.whatsapp_fallback)
}

@Composable
fun MyBookingsScreen(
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
            is Load.Failed -> item { ErrorState(load.code, vm::retry) }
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
                            onCancel = { cancelTarget = b },
                            onCourt = { onCourt(b.court.id) },
                            onWhatsappMissing = vm::whatsappMissing,
                        )
                    }
                }
            }
        }
    }

    cancelTarget?.let { b ->
        CpDialog(
            stringResource(R.string.cancel_title), { cancelTarget = null },
            body = cancellationPolicyLabel(),
        ) {
            CpButton(
                stringResource(R.string.cancel_confirm), { vm.cancel(b.id); cancelTarget = null }, Modifier.fillMaxWidth(),
                style = BtnStyle.OutlineDanger,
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
    onCancel: () -> Unit,
    onCourt: () -> Unit,
    onWhatsappMissing: () -> Unit,
) {
    val context = LocalContext.current
    val share = bookingShareText(b)
    val upcoming = b.isUpcoming(now)
    CpCard(modifier, onClick = onCourt) {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            CourtImage(b.court.coverUrl, null, Modifier.size(56.dp).clip(CpShapes.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(b.court.name, style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(bookingWhen(b), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
            BookingStatusBadge(b.status)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            // Unpaid bookings are released by the server at this time.
            val holdUntil = b.expiresAt
            if (b.status == BookingStatus.PENDING && holdUntil != null) {
                CpBadge(
                    stringResource(R.string.pending_until, TimeUtils.clockLabel(holdUntil)), icon = Icons.Outlined.Schedule,
                    container = CpColors.Warning.copy(alpha = 0.12f), content = CpColors.Warning,
                    border = CpColors.Warning.copy(alpha = 0.4f), style = CpTheme.type.labelSm,
                )
            } else {
                Box(Modifier)
            }
            Text(stringResource(R.string.price_cash, priceLabel(b.price)), style = CpTheme.type.labelLg, color = CpColors.Primary)
        }
        if (upcoming) {
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                CpButton(
                    stringResource(R.string.action_share), { if (!Intents.shareWhatsApp(context, share)) onWhatsappMissing() },
                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.AutoMirrored.Outlined.Chat, iconTint = CpColors.Primary,
                )
                CpButton(
                    stringResource(R.string.action_maps), { openBookingMap(context, b) },
                    Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.Map, iconTint = CpColors.Primary,
                )
                // Only before the match starts (the server refuses later and the error is shown if it does).
                if (b.canCancel(now)) {
                    CpButton(
                        stringResource(R.string.action_cancel), onCancel, Modifier.weight(1f), style = BtnStyle.OutlineDanger,
                        size = BtnSize.Sm, loading = busy == "cancel:${b.id}",
                    )
                }
            }
        }
    }
}
