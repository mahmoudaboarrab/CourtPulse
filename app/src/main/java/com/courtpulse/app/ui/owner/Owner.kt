package com.courtpulse.app.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material.icons.outlined.Verified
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtEdit
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.LogEntry
import com.courtpulse.app.domain.NoShowRepository
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.OwnerStats
import com.courtpulse.app.domain.ReportStatus
import com.courtpulse.app.domain.Slot
import com.courtpulse.app.domain.SlotState
import com.courtpulse.app.domain.Surface
import com.courtpulse.app.ui.OwnerObjectionRoute
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.Loader
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.LocalNow
import com.courtpulse.app.ui.common.areaLabel
import com.courtpulse.app.ui.common.mapsUrl
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CodePill
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpIconButton
import com.courtpulse.app.ui.components.CpSwitch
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
import com.courtpulse.app.ui.components.SearchField
import com.courtpulse.app.ui.components.SegmentedTabs
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.components.stateColor
import com.courtpulse.app.ui.player.AmenitiesEditor
import com.courtpulse.app.ui.player.BookingStatusBadge
import com.courtpulse.app.ui.player.EventLogCard
import com.courtpulse.app.ui.player.PhotosEditor
import com.courtpulse.app.ui.player.ReportBadge
import com.courtpulse.app.ui.player.StatusNote
import com.courtpulse.app.ui.player.SurfacePicker
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// ───────────────────────────── Shared ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
private fun OwnerRepository.myCourtBookings(): Flow<List<Booking>> =
    observeMyCourt().flatMapLatest { c -> if (c == null) flowOf(emptyList()) else observeCourtBookings(c.id) }

@Composable
private fun courtHeaderTitle(court: Court?): String {
    val lang = LocalAppLanguage.current
    return court?.let { it.displayName(lang) + " - " + areaLabel(it.area) }.orEmpty()
}

@Composable
private fun NoCourtState() {
    EmptyState(Icons.Outlined.Stadium, stringResource(R.string.owner_no_court_title), stringResource(R.string.owner_no_court_body))
}

// ───────────────────────────── 16. Owner dashboard ─────────────────────────────

data class OwnerDashboardUi(
    val load: Load<Unit> = Load.Loading,
    val court: Court? = null,
    val stats: OwnerStats = OwnerStats(0, 0, 0, 0, 0),
    val bookings: List<Booking> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OwnerDashboardViewModel @Inject constructor(private val owner: OwnerRepository, courts: CourtRepository) : CpViewModel() {
    private val loader = Loader(viewModelScope) { courts.refresh() }
    private val stats = owner.observeMyCourt().flatMapLatest { c ->
        if (c == null) flowOf(OwnerStats(0, 0, 0, 0, 0)) else owner.observeStats(c.id)
    }
    val ui: StateFlow<OwnerDashboardUi> = combine(loader.state, owner.observeMyCourt(), stats, owner.myCourtBookings()) { l, c, s, b ->
        OwnerDashboardUi(l, c, s, b)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OwnerDashboardUi())

    fun retry() = loader.reload()
}

@Composable
fun OwnerDashboardScreen(
    onBookings: () -> Unit,
    onSlots: () -> Unit,
    onEditCourt: () -> Unit,
    onObjection: (Long) -> Unit,
    vm: OwnerDashboardViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val now = LocalNow.current
    val today = TimeUtils.today(now)

    Column(Modifier.fillMaxSize().background(CpColors.Surface).verticalScroll(rememberScrollState())) {
        TabHeader(stringResource(R.string.owner_dashboard), overline = courtHeaderTitle(ui.court).ifBlank { null })
        when {
            ui.load == Load.Failed -> ErrorState(vm::retry)
            ui.load == Load.Loading -> Column(Modifier.padding(horizontal = CpSpacing.page), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        Skeleton(Modifier.weight(1f).height(96.dp))
                        Skeleton(Modifier.weight(1f).height(96.dp))
                    }
                }
                Skeleton(Modifier.fillMaxWidth().height(180.dp))
            }
            ui.court == null -> NoCourtState()
            else -> Column(
                Modifier.padding(start = CpSpacing.page, end = CpSpacing.page, bottom = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                // Stats 2×2
                val s = ui.stats
                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                    StatCard(stringResource(R.string.owner_stat_total), s.total, Icons.Outlined.CalendarMonth, CpColors.Primary, Modifier.weight(1f))
                    StatCard(stringResource(R.string.owner_stat_attended), s.attended, Icons.Outlined.HowToReg, CpColors.Primary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                    StatCard(stringResource(R.string.owner_stat_cancelled), s.cancelled, Icons.Outlined.EventBusy, CpColors.OnSurfaceVariant, Modifier.weight(1f))
                    StatCard(stringResource(R.string.owner_stat_no_show), s.noShow, Icons.Outlined.PersonOff, CpColors.Error, Modifier.weight(1f))
                }

                // Pending objections
                val pending = ui.bookings.filter { it.report?.status == ReportStatus.OBJECTION_PENDING }
                if (pending.isNotEmpty()) {
                    CpCard(border = CpColors.Warning.copy(alpha = 0.4f), container = CpColors.Warning.copy(alpha = 0.08f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Icons.Outlined.Gavel, CpColors.Warning)
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.owner_objections_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                                Text(stringResource(R.string.owner_objections_count, pending.size), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                            }
                        }
                        pending.forEach { b ->
                            Row(
                                Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                                    .clickable(role = Role.Button) { onObjection(b.id) }.padding(CpSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(b.playerName, style = CpTheme.type.labelLg, color = CpColors.OnSurface)
                                    Text(TimeUtils.dayMonth(b.date, lang) + " • " + b.timeRange, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = CpColors.Warning, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Quick actions
                Text(stringResource(R.string.owner_actions), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                ActionRow(Icons.Outlined.QrCodeScanner, stringResource(R.string.owner_action_bookings), stringResource(R.string.owner_action_bookings_body), onBookings)
                ActionRow(Icons.Outlined.Schedule, stringResource(R.string.owner_action_slots), stringResource(R.string.owner_action_slots_body), onSlots)
                ActionRow(Icons.Outlined.EditNote, stringResource(R.string.owner_action_edit), stringResource(R.string.owner_action_edit_body), onEditCourt)

                // Today
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.owner_today), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                    Text(
                        stringResource(R.string.owner_view_all), style = CpTheme.type.labelMd, color = CpColors.Primary,
                        modifier = Modifier.clip(CpShapes.sm).clickable(onClick = onBookings).padding(CpSpacing.xs),
                    )
                }
                val todays = ui.bookings.filter { it.date == today && it.status != BookingStatus.CANCELLED }.sortedBy { it.slotId }
                if (todays.isEmpty()) {
                    Text(stringResource(R.string.owner_today_empty), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                } else {
                    CpCard(padding = PaddingValues(0.dp), gap = 0.dp) {
                        todays.forEachIndexed { i, b ->
                            if (i > 0) HDivider()
                            Row(
                                Modifier.fillMaxWidth().clickable(onClick = onBookings).padding(CpSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
                            ) {
                                LtrText(TimeUtils.hourLabel(b.slotId), CpTheme.type.monoTitle, CpColors.Primary)
                                Column(Modifier.weight(1f)) {
                                    Text(b.playerName, style = CpTheme.type.labelLg, color = CpColors.OnSurface, maxLines = 1)
                                    LtrText("#" + b.code, CpTheme.type.monoSm, CpColors.OnSurfaceVariant)
                                }
                                BookingStatusBadge(b.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, icon: ImageVector, tint: Color, modifier: Modifier) {
    CpCard(modifier, gap = CpSpacing.sm) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LtrText(value.toString(), CpTheme.type.monoStat, CpColors.OnSurface)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, body: String, onClick: () -> Unit) {
    CpCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, CpColors.Primary, shape = CpShapes.md)
            Column(Modifier.weight(1f)) {
                Text(title, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                Text(body, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

// ───────────────────────────── 17. Owner bookings + code search ─────────────────────────────

@HiltViewModel
class OwnerBookingsViewModel @Inject constructor(
    private val owner: OwnerRepository,
    private val noShows: NoShowRepository,
    courts: CourtRepository,
) : CpViewModel() {
    private val loader = Loader(viewModelScope) { courts.refresh() }
    val court: StateFlow<Court?> = owner.observeMyCourt().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val bookings: StateFlow<Load<List<Booking>>> = combine(loader.state, owner.myCourtBookings()) { l, b ->
        when (l) {
            Load.Loading -> Load.Loading
            Load.Failed -> Load.Failed
            is Load.Ready -> Load.Ready(b)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    /** null = no search; -1 = not found; else booking id. */
    private val _found = MutableStateFlow<Long?>(null)
    val found: StateFlow<Long?> = _found.asStateFlow()

    fun retry() = loader.reload()

    fun setQuery(q: String) {
        val digits = q.filter(Char::isDigit).take(6)
        _query.value = digits
        _found.value = null
        if (digits.length == 6) search(digits)
    }

    private fun search(code: String) = action("search") {
        val c = court.value ?: owner.observeMyCourt().filterNotNull().first()
        _found.value = owner.findByCode(c.id, code)?.id ?: -1L
    }

    fun confirm(id: Long) = action("confirm:$id") {
        owner.confirmPaymentAndAttendance(id)
        toast(R.string.owner_confirmed)
    }

    fun report(id: Long, note: String) = action("report:$id") {
        noShows.report(id, note.trim().ifBlank { null })
        toast(R.string.owner_reported)
    }

    fun tooEarly() = message(com.courtpulse.app.ui.common.UiMessage.Error(ErrorCode.NO_SHOW_TOO_EARLY))
}

@Composable
fun OwnerBookingsScreen(onBack: () -> Unit, onObjection: (Long) -> Unit, vm: OwnerBookingsViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val court by vm.court.collectAsStateWithLifecycle()
    val load by vm.bookings.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val found by vm.found.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val now = LocalNow.current
    val today = TimeUtils.today(now)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var confirmTarget by remember { mutableStateOf<Booking?>(null) }
    var reportTarget by remember { mutableStateOf<Booking?>(null) }

    val onConfirm: (Booking) -> Unit = { confirmTarget = it }
    val onReport: (Booking) -> Unit = { b -> if (b.canReportNoShow(now)) reportTarget = b else vm.tooEarly() }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(courtHeaderTitle(court).ifBlank { stringResource(R.string.owner_action_bookings) }, onBack, border = false)
            Text(
                stringResource(R.string.owner_bookings_subtitle), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = CpSpacing.sm),
            )
            HDivider()
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.md),
            ) {
                item {
                    SearchField(query, vm::setQuery, stringResource(R.string.owner_search_placeholder))
                }
                val all = (load as? Load.Ready)?.value
                if (query.isNotEmpty()) {
                    item { Text(stringResource(R.string.owner_search_result), style = CpTheme.type.titleMd, color = CpColors.OnSurface) }
                    when {
                        busy == "search" || (query.length == 6 && found == null) -> item { LoadingState() }
                        query.length < 6 -> item { Text(stringResource(R.string.owner_search_hint), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant) }
                        else -> {
                            val b = all?.firstOrNull { it.id == found }
                            if (b == null) {
                                item { EmptyState(Icons.Outlined.QrCodeScanner, stringResource(R.string.owner_search_none)) }
                            } else {
                                item(key = "found") { OwnerBookingCard(b, now, busy, lang, onConfirm, onReport, onObjection) }
                            }
                        }
                    }
                } else {
                    item {
                        SegmentedTabs(
                            listOf(stringResource(R.string.owner_tab_today), stringResource(R.string.owner_tab_upcoming), stringResource(R.string.owner_tab_past)),
                            tab, { tab = it },
                        )
                    }
                    when (load) {
                        Load.Loading -> items(3) { Skeleton(Modifier.fillMaxWidth().height(150.dp)) }
                        Load.Failed -> item { ErrorState(vm::retry) }
                        is Load.Ready -> {
                            val list = (all ?: emptyList()).filter {
                                when (tab) {
                                    0 -> it.date == today
                                    1 -> it.date > today
                                    else -> it.date < today
                                }
                            }.let { l ->
                                val sorted = l.sortedWith(compareBy<Booking>({ it.date }, { it.slotId }))
                                if (tab == 2) sorted.reversed() else sorted
                            }
                            if (list.isEmpty()) {
                                item { EmptyState(Icons.Outlined.CalendarMonth, stringResource(R.string.owner_bookings_empty)) }
                            } else {
                                list.groupBy { it.date }.forEach { (date, dayList) ->
                                    item(key = "h$date") {
                                        val label = TimeUtils.fullDay(date, lang)
                                        Text(
                                            if (date == today) stringResource(R.string.owner_day_today, label) else label,
                                            style = CpTheme.type.titleMd, color = CpColors.OnSurfaceVariant,
                                            modifier = Modifier.padding(top = CpSpacing.sm),
                                        )
                                    }
                                    items(dayList, key = { it.id }) { b -> OwnerBookingCard(b, now, busy, lang, onConfirm, onReport, onObjection) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmTarget?.let { b ->
        CpDialog(
            stringResource(R.string.owner_confirm_title), { confirmTarget = null },
            body = stringResource(R.string.owner_confirm_body, priceLabel(b.price), b.playerName),
        ) {
            CpButton(stringResource(R.string.owner_confirm_payment), { vm.confirm(b.id); confirmTarget = null }, Modifier.fillMaxWidth())
            CpButton(stringResource(R.string.action_cancel), { confirmTarget = null }, Modifier.fillMaxWidth(), style = BtnStyle.Secondary)
        }
    }
    reportTarget?.let { b ->
        var note by rememberSaveable { mutableStateOf("") }
        CpDialog(
            stringResource(R.string.owner_no_show_title), { reportTarget = null },
            body = stringResource(R.string.owner_no_show_body, b.playerName),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                CodePill(b.code, hash = true)
                LtrText(b.timeRange, CpTheme.type.monoSm, CpColors.OnSurfaceVariant)
            }
            CpTextField(
                note, { note = it.take(200) }, Modifier.fillMaxWidth(), label = stringResource(R.string.owner_no_show_note),
                singleLine = false, minLines = 2,
            )
            CpButton(
                stringResource(R.string.owner_no_show_confirm), { vm.report(b.id, note); reportTarget = null }, Modifier.fillMaxWidth(),
                style = BtnStyle.Danger,
            )
            CpButton(stringResource(R.string.action_cancel), { reportTarget = null }, Modifier.fillMaxWidth(), style = BtnStyle.Secondary)
        }
    }
}

@Composable
private fun OwnerBookingCard(
    b: Booking,
    now: Long,
    busy: String?,
    lang: AppLanguage,
    onConfirm: (Booking) -> Unit,
    onReport: (Booking) -> Unit,
    onObjection: (Long) -> Unit,
) {
    CpCard {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(b.playerName, style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1)
                Text(TimeUtils.dayMonth(b.date, lang), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
            BookingStatusBadge(b.status)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                LtrText(b.timeRange, CpTheme.type.monoSm, CpColors.OnSurface)
                CodePill(b.code, hash = true)
            }
            Text(stringResource(R.string.price_cash, priceLabel(b.price)), style = CpTheme.type.labelLg, color = CpColors.Primary)
        }
        if (b.arrivedAt != null && b.status == BookingStatus.CONFIRMED) {
            CpBadge(
                stringResource(R.string.owner_arrived, TimeUtils.clockLabel(b.arrivedAt)), icon = Icons.Outlined.HowToReg,
                container = CpColors.Primary.copy(alpha = 0.12f), border = CpColors.Primary.copy(alpha = 0.4f),
            )
        }
        if (b.report != null) ReportBadge(b)
        when {
            b.status == BookingStatus.CONFIRMED -> {
                CpButton(
                    stringResource(R.string.owner_confirm_payment), { onConfirm(b) }, Modifier.fillMaxWidth(),
                    icon = Icons.Outlined.Verified, loading = busy == "confirm:${b.id}",
                )
                val canReport = b.canReportNoShow(now)
                CpButton(
                    stringResource(R.string.owner_report_no_show), { onReport(b) }, Modifier.fillMaxWidth(),
                    style = BtnStyle.OutlineDanger, icon = Icons.Outlined.PersonOff, loading = busy == "report:${b.id}",
                    enabled = true,
                )
                if (!canReport) {
                    Text(
                        stringResource(R.string.owner_no_show_wait, TimeUtils.clockLabel(b.startAt + TimeUtils.NO_SHOW_AFTER_MS)),
                        style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                    )
                }
            }
            b.report?.status == ReportStatus.OBJECTION_PENDING -> CpButton(
                stringResource(R.string.owner_reply_objection), { onObjection(b.id) }, Modifier.fillMaxWidth(),
                style = BtnStyle.Secondary, icon = Icons.Outlined.Gavel, iconTint = CpColors.Warning,
            )
            b.report != null -> CpButton(
                stringResource(R.string.action_details), { onObjection(b.id) }, Modifier.fillMaxWidth(), style = BtnStyle.Muted, size = BtnSize.Sm,
            )
        }
    }
}

// ───────────────────────────── 18. Manage slots ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ManageSlotsViewModel @Inject constructor(
    private val owner: OwnerRepository,
    courts: CourtRepository,
    clock: AppClock,
) : CpViewModel() {
    private val today = TimeUtils.today(clock.now())
    val days: List<LocalDate> = (0 until TimeUtils.BOOKING_DAYS_AHEAD).map { today.plusDays(it.toLong()) }
    private val _day = MutableStateFlow(today)
    val day: StateFlow<LocalDate> = _day.asStateFlow()
    val court: StateFlow<Court?> = owner.observeMyCourt().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val slots: StateFlow<List<Slot>?> = combine(owner.observeMyCourt(), _day) { c, d -> c to d }
        .flatMapLatest { (c, d) -> if (c == null) flowOf(null) else courts.observeSlots(c.id, d) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _open = MutableStateFlow<Int?>(null)
    private val _close = MutableStateFlow<Int?>(null)
    val open: StateFlow<Int?> = _open.asStateFlow()
    val close: StateFlow<Int?> = _close.asStateFlow()

    init {
        viewModelScope.launch {
            val c = owner.observeMyCourt().filterNotNull().first()
            _open.value = c.openHour
            _close.value = if (c.closeHour <= c.openHour) c.closeHour + 24 else c.closeHour
        }
    }

    fun selectDay(d: LocalDate) { _day.value = d }

    fun tap(s: Slot, dayClosed: Boolean) {
        when (s.state) {
            SlotState.BOOKED -> message(com.courtpulse.app.ui.common.UiMessage.Error(ErrorCode.BOOKED_SLOT_LOCKED))
            SlotState.PAST -> message(com.courtpulse.app.ui.common.UiMessage.Error(ErrorCode.PAST_SLOT_LOCKED))
            SlotState.AVAILABLE, SlotState.CLOSED -> {
                if (dayClosed) return
                val closing = s.state == SlotState.AVAILABLE
                action("slot:${s.slotId}") {
                    owner.setSlotClosed(s.courtId, s.date, s.slotId, closing)
                    toast(if (closing) R.string.slot_closed_toast else R.string.slot_opened_toast, s.label)
                }
            }
        }
    }

    fun setDayClosed(closed: Boolean) {
        val c = court.value ?: return
        action("day") {
            owner.setDayClosed(c.id, _day.value, closed)
            toast(if (closed) R.string.day_closed_toast else R.string.day_opened_toast)
        }
    }

    fun stepOpen(delta: Int) = _open.update { o ->
        val n = ((o ?: 16) + delta).coerceIn(0, 23)
        _close.update { c -> (c ?: (n + 1)).coerceIn(n + 1, n + 24) }
        n
    }

    fun stepClose(delta: Int) {
        val o = _open.value ?: return
        _close.update { c -> ((c ?: (o + 1)) + delta).coerceIn(o + 1, o + 24) }
    }

    fun saveHours() {
        val c = court.value ?: return
        val o = _open.value ?: return
        val cl = _close.value ?: return
        action("hours") {
            owner.setWorkingHours(c.id, o, cl)
            toast(R.string.slots_hours_saved)
        }
    }
}

@Composable
fun ManageSlotsScreen(onBack: () -> Unit, vm: ManageSlotsViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val court by vm.court.collectAsStateWithLifecycle()
    val slots by vm.slots.collectAsStateWithLifecycle()
    val day by vm.day.collectAsStateWithLifecycle()
    val open by vm.open.collectAsStateWithLifecycle()
    val close by vm.close.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.slots_title), onBack)
            if (court == null) {
                LoadingState()
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
            ) {
                // Day strip
                val listState = rememberLazyListState()
                LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    items(vm.days) { d -> OwnerDayCell(d, d == day, lang) { vm.selectDay(d) } }
                }
                val list = slots
                val dayClosed = list != null && list.isNotEmpty() &&
                    list.filter { it.state != SlotState.BOOKED && it.state != SlotState.PAST }.let { f -> f.isNotEmpty() && f.all { it.manuallyClosed } }
                // Close whole day
                CpCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.slots_close_day), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                            Text(stringResource(R.string.slots_close_day_body), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                        }
                        CpSwitch(dayClosed, { vm.setDayClosed(it) }, enabled = busy == null)
                    }
                }
                // Slots grid
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(TimeUtils.fullDay(day, lang), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                    Text(stringResource(R.string.slots_hint), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    Legend()
                    when {
                        list == null -> LoadingState()
                        list.isEmpty() -> Text(stringResource(R.string.slot_none_day), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                        else -> list.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                row.forEach { s -> OwnerSlotCell(s, Modifier.weight(1f), busy == "slot:${s.slotId}") { vm.tap(s, dayClosed) } }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                // Working hours
                CpCard {
                    Text(stringResource(R.string.slots_hours_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        HourStepper(stringResource(R.string.slots_open_at), open, Modifier.weight(1f)) { vm.stepOpen(it) }
                        HourStepper(stringResource(R.string.slots_close_at), close, Modifier.weight(1f)) { vm.stepClose(it) }
                    }
                    CpButton(
                        stringResource(R.string.slots_hours_save), vm::saveHours, Modifier.fillMaxWidth(), style = BtnStyle.Secondary,
                        loading = busy == "hours",
                    )
                }
            }
        }
    }
}

@Composable
private fun HourStepper(label: String, hour: Int?, modifier: Modifier, onStep: (Int) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        Text(label, style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
        Row(
            Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                .border(1.dp, CpColors.Outline, CpShapes.md).padding(CpSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CpIconButton(Icons.Outlined.Remove, stringResource(R.string.cd_decrease), { onStep(-1) }, size = 32.dp, iconSize = 18.dp)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                LtrText(hour?.let { TimeUtils.hourLabel(it) } ?: "--:--", CpTheme.type.monoTitle, CpColors.OnSurface)
            }
            CpIconButton(Icons.Outlined.Add, stringResource(R.string.cd_increase), { onStep(1) }, size = 32.dp, iconSize = 18.dp)
        }
    }
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        LegendDot(CpColors.Primary, stringResource(R.string.slots_legend_open))
        LegendDot(CpColors.Error, stringResource(R.string.slots_legend_closed))
        LegendDot(CpColors.Warning, stringResource(R.string.slots_legend_booked))
        LegendDot(CpColors.Outline, stringResource(R.string.slots_legend_past))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        Box(Modifier.size(10.dp).clip(CpShapes.full).background(color))
        Text(label, style = CpTheme.type.labelSm, color = CpColors.OnSurfaceVariant)
    }
}

@Composable
private fun OwnerDayCell(date: LocalDate, selected: Boolean, lang: AppLanguage, onClick: () -> Unit) {
    val bg = stateColor(if (selected) CpColors.Primary else CpColors.SurfaceContainer)
    Column(
        Modifier.width(68.dp).clip(CpShapes.md).background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, CpColors.OutlineVariant, CpShapes.md))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = CpSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Text(TimeUtils.shortDayName(date, lang), style = CpTheme.type.labelSm, color = if (selected) CpColors.OnPrimary else CpColors.OnSurfaceVariant, maxLines = 1)
        Text(TimeUtils.dd(date), style = CpTheme.type.monoTitle, color = if (selected) CpColors.OnPrimary else CpColors.OnSurface)
    }
}

@Composable
private fun OwnerSlotCell(slot: Slot, modifier: Modifier, loading: Boolean, onClick: () -> Unit) {
    val (bg, fg, border) = when (slot.state) {
        SlotState.AVAILABLE -> Triple(CpColors.Primary.copy(alpha = 0.10f), CpColors.Primary, CpColors.Primary.copy(alpha = 0.4f))
        SlotState.CLOSED -> Triple(CpColors.Error.copy(alpha = 0.10f), CpColors.Error, CpColors.Error.copy(alpha = 0.4f))
        SlotState.BOOKED -> Triple(CpColors.Warning.copy(alpha = 0.10f), CpColors.Warning, CpColors.Warning.copy(alpha = 0.4f))
        SlotState.PAST -> Triple(CpColors.SurfaceContainerLowest, CpColors.OnSurfaceVariant, CpColors.OutlineVariant)
    }
    Column(
        modifier.clip(CpShapes.md).background(stateColor(bg)).border(1.dp, border, CpShapes.md)
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = CpSpacing.sm, horizontal = CpSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        LtrText(
            slot.label,
            CpTheme.type.monoSm.copy(textDecoration = if (slot.state == SlotState.PAST) TextDecoration.LineThrough else null),
            if (loading) CpColors.OnSurfaceVariant else fg,
        )
        when (slot.state) {
            SlotState.BOOKED -> LtrText("#" + (slot.bookingCode ?: ""), CpTheme.type.labelSm, CpColors.OnSurfaceVariant)
            SlotState.CLOSED, SlotState.PAST -> Icon(Icons.Outlined.Lock, null, tint = fg, modifier = Modifier.size(12.dp))
            SlotState.AVAILABLE -> Text(stringResource(R.string.slots_legend_open), style = CpTheme.type.labelSm, color = CpColors.OnSurfaceVariant)
        }
    }
}

// ───────────────────────────── 19. Edit court ─────────────────────────────

data class EditCourtForm(
    val name: String = "",
    val mapsLink: String = "",
    val phone: String = "",
    val surface: Surface = Surface.ARTIFICIAL,
    val price: String = "",
    val light: Boolean = false,
    val shower: Boolean = false,
    val parking: Boolean = false,
    val cafeteria: Boolean = false,
    val workingHours: String = "",
    val policy: String = "",
    val photos: List<String> = emptyList(),
    val showErrors: Boolean = false,
) {
    val priceInt get() = price.toIntOrNull()?.takeIf { it > 0 }
    val valid get() = name.isNotBlank() && priceInt != null && photos.size in 3..5 && phone.count { it.isDigit() } >= 10
}

@HiltViewModel
class EditCourtViewModel @Inject constructor(private val owner: OwnerRepository) : CpViewModel() {
    val court: StateFlow<Court?> = owner.observeMyCourt().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _form = MutableStateFlow<EditCourtForm?>(null)
    val form: StateFlow<EditCourtForm?> = _form.asStateFlow()
    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()

    fun prefill(c: Court, defaultPolicy: String, defaultHours: String) {
        if (_form.value != null) return
        _form.value = EditCourtForm(
            c.name, mapsUrl(c.lat, c.lng), c.phone, c.surface, c.pricePerHour.toString(), c.hasLight, c.hasShower, c.hasParking,
            c.hasCafeteria, c.workingHoursText ?: defaultHours, c.cancellationPolicy ?: defaultPolicy, c.photos,
        )
    }

    fun update(f: (EditCourtForm) -> EditCourtForm) = _form.update { it?.let(f) }
    fun addPhotos(uris: List<String>) = update { it.copy(photos = (it.photos + uris).distinct().take(5)) }
    fun removePhoto(p: String) = update { it.copy(photos = it.photos - p) }
    fun samplePhotos() = addPhotos(listOf("court_4_1", "court_5_2", "court_6_3"))

    fun save() {
        val f = _form.value ?: return
        val c = court.value ?: return
        if (!f.valid) {
            update { it.copy(showErrors = true) }
            toast(if (f.photos.size !in 3..5) R.string.apply_err_photos else R.string.err_validation)
            return
        }
        action("save") {
            owner.updateCourt(
                c.id,
                CourtEdit(
                    f.name.trim(), f.mapsLink.trim(), f.phone.trim(), f.surface, f.priceInt!!, f.light, f.shower, f.parking, f.cafeteria,
                    f.workingHours.trim(), f.policy.trim(), f.photos,
                ),
            )
            toast(R.string.edit_saved)
            _saved.emit(Unit)
        }
    }
}

@Composable
fun EditCourtScreen(onBack: () -> Unit, vm: EditCourtViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val court by vm.court.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val defaultPolicy = stringResource(R.string.policy_cancel_body_court)
    val c = court
    val defaultHours = c?.let { stringResource(R.string.working_hours_daily, TimeUtils.hourLabel(it.openHour) + " – " + TimeUtils.hourLabel(it.closeHour)) }.orEmpty()
    LaunchedEffect(c?.id) { if (c != null) vm.prefill(c, defaultPolicy, defaultHours) }
    LaunchedEffect(vm) { vm.saved.collect { onBack() } }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.edit_title), onBack, border = false)
            Text(
                stringResource(R.string.edit_subtitle), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = CpSpacing.sm),
            )
            HDivider()
            val f = form
            if (f == null) {
                LoadingState()
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                PhotosEditor(f.photos, f.showErrors && f.photos.size !in 3..5, vm::addPhotos, vm::removePhoto, vm::samplePhotos)
                CpTextField(
                    f.name, { v -> vm.update { it.copy(name = v.take(60)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_court_name), isError = f.showErrors && f.name.isBlank(),
                )
                CpTextField(
                    f.mapsLink, { v -> vm.update { it.copy(mapsLink = v.take(200)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.edit_maps), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                CpTextField(
                    f.phone, { v -> vm.update { it.copy(phone = v.filter { ch -> ch.isDigit() || ch == '+' }.take(15)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_phone), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = f.showErrors && f.phone.count { it.isDigit() } < 10,
                )
                SurfacePicker(f.surface) { s -> vm.update { it.copy(surface = s) } }
                CpTextField(
                    f.price, { v -> vm.update { it.copy(price = v.filter(Char::isDigit).take(5)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_price), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = f.showErrors && f.priceInt == null,
                )
                CpTextField(
                    f.workingHours, { v -> vm.update { it.copy(workingHours = v.take(80)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_hours),
                )
                AmenitiesEditor(
                    f.light, f.shower, f.parking, f.cafeteria,
                    onLight = { v -> vm.update { it.copy(light = v) } },
                    onShower = { v -> vm.update { it.copy(shower = v) } },
                    onParking = { v -> vm.update { it.copy(parking = v) } },
                    onCafeteria = { v -> vm.update { it.copy(cafeteria = v) } },
                )
                CpTextField(
                    f.policy, { v -> vm.update { it.copy(policy = v.take(300)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.edit_policy), singleLine = false, minLines = 3,
                )
            }
            BottomBar {
                CpButton(stringResource(R.string.edit_save), vm::save, Modifier.weight(1f), loading = busy == "save")
            }
        }
    }
}

// ───────────────────────────── 20. Owner reply to objection ─────────────────────────────

@HiltViewModel
class OwnerObjectionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    bookings: BookingRepository,
    private val noShows: NoShowRepository,
) : CpViewModel() {
    private val bookingId = savedState.toRoute<OwnerObjectionRoute>().bookingId
    val booking: StateFlow<Booking?> = bookings.observeBooking(bookingId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val log: StateFlow<List<LogEntry>> = noShows.observeLog(bookingId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun reply(accept: Boolean) = action(if (accept) "accept" else "reject") {
        noShows.replyToObjection(bookingId, accept)
        toast(if (accept) R.string.objr_accepted else R.string.objr_rejected)
    }
}

@Composable
fun OwnerObjectionScreen(onBack: () -> Unit, vm: OwnerObjectionViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val booking by vm.booking.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.objr_title), onBack)
            val b = booking
            if (b == null) {
                LoadingState()
                return@Column
            }
            val r = b.report
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                CpCard(border = CpColors.Warning.copy(alpha = 0.4f), container = CpColors.Warning.copy(alpha = 0.08f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.Gavel, CpColors.Warning)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.objr_player), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                            Text(b.playerName, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                        }
                        if (r != null) ReportBadge(b)
                    }
                    Text(stringResource(R.string.objr_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant)
                }
                CpCard {
                    Text(stringResource(R.string.objection_details), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                    InfoGrid(
                        listOf(
                            { m -> InfoCell(stringResource(R.string.label_code), "#" + b.code, m, valueStyle = CpTheme.type.monoSm, valueColor = CpColors.Primary) },
                            { m -> InfoCell(stringResource(R.string.label_date), TimeUtils.dayMonthYear(b.date, lang), m) },
                            { m -> InfoCell(stringResource(R.string.label_time), b.timeRange, m, valueStyle = CpTheme.type.monoSm) },
                            { m -> InfoCell(stringResource(R.string.label_price), priceLabel(b.price), m) },
                        ),
                    )
                    HDivider()
                    InfoCell(stringResource(R.string.objr_report_note), r?.note ?: stringResource(R.string.objr_no_note))
                    InfoCell(stringResource(R.string.objr_objection_note), r?.objectionNote ?: stringResource(R.string.objr_no_note))
                }
                when (r?.status) {
                    ReportStatus.OBJECTION_PENDING -> Unit
                    ReportStatus.CANCELLED -> StatusNote(stringResource(R.string.objr_accepted), CpColors.Primary)
                    ReportStatus.OBJECTION_REJECTED -> StatusNote(stringResource(R.string.objr_rejected), CpColors.Error)
                    ReportStatus.ACTIVE -> StatusNote(stringResource(R.string.objr_waiting), CpColors.OnSurfaceVariant)
                    null -> StatusNote(stringResource(R.string.err_invalid_state), CpColors.OnSurfaceVariant)
                }
                EventLogCard(log)
            }
            if (r?.status == ReportStatus.OBJECTION_PENDING) {
                BottomBar {
                    CpButton(
                        stringResource(R.string.objr_reject), { vm.reply(false) }, Modifier.weight(1f), style = BtnStyle.OutlineDanger,
                        loading = busy == "reject",
                    )
                    CpButton(stringResource(R.string.objr_accept), { vm.reply(true) }, Modifier.weight(1f), loading = busy == "accept")
                }
            }
        }
    }
}
