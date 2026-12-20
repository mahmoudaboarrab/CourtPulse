package com.courtpulse.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.Slot
import com.courtpulse.app.ui.CourtRoute
import com.courtpulse.app.ui.SlotPickerRoute
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Intents
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.areaLabel
import com.courtpulse.app.ui.common.cancellationPolicyLabel
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.common.workingHoursLabel
import com.courtpulse.app.ui.components.BackButton
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.LoadingState
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.stateColor
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// ───────────────────────────── 5. Court details ─────────────────────────────

data class CourtDetailsUi(
    val court: Load<Court> = Load.Loading,
    /** Free slots of today only (GET fields/{id}/slots?date=today). */
    val todaySlots: List<Slot> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)

@HiltViewModel
class CourtDetailsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val courts: CourtRepository,
    clock: AppClock,
) : CpViewModel() {
    val courtId = savedState.toRoute<CourtRoute>().courtId
    private val today = TimeUtils.today(clock.now())

    private val court = MutableStateFlow<Load<Court>>(Load.Loading)
    private val todaySlots = MutableStateFlow<List<Slot>>(emptyList())

    val ui: StateFlow<CourtDetailsUi> = combine(court, todaySlots) { c, s -> CourtDetailsUi(c, s, today) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourtDetailsUi(today = today))

    init {
        reload()
    }

    private fun reload() {
        load(court) { courts.court(courtId) }
        // Today's slots are a bonus on this page: if they fail the court still shows and the picker retries on its own.
        viewModelScope.launch {
            todaySlots.value = try {
                courts.slots(courtId, today).filter { it.available }
            } catch (_: CpException) {
                emptyList()
            }
        }
    }

    fun retry() = reload()
}

@Composable
fun CourtDetailsScreen(
    onBack: () -> Unit,
    onBook: (courtId: Long, date: String?, slotId: Int?) -> Unit,
    vm: CourtDetailsViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    when (val load = ui.court) {
        Load.Loading -> FullScreenBox {
            Column(Modifier.fillMaxSize()) {
                Skeleton(Modifier.fillMaxWidth().aspectRatio(16f / 9f), CpShapes.sm)
                Column(Modifier.padding(CpSpacing.page), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                    Skeleton(Modifier.fillMaxWidth(0.7f).height(28.dp), CpShapes.sm)
                    Skeleton(Modifier.fillMaxWidth(0.5f).height(16.dp), CpShapes.sm)
                    Skeleton(Modifier.fillMaxWidth().height(44.dp), CpShapes.md)
                    Skeleton(Modifier.fillMaxWidth().height(120.dp))
                }
            }
            BackButton(onBack, Modifier.statusBarsPadding().padding(CpSpacing.page))
        }
        is Load.Failed -> FullScreenBox {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("", onBack, border = false)
                ErrorState(load.code, vm::retry)
            }
        }
        is Load.Ready -> CourtDetailsContent(load.value, ui, onBack, onBook)
    }
}

@Composable
private fun CourtDetailsContent(
    court: Court,
    ui: CourtDetailsUi,
    onBack: () -> Unit,
    onBook: (Long, String?, Int?) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // Photo gallery (pager): the cover photo comes first
                val urls = court.photos.sortedByDescending { it.isCover }.map { it.url }
                    .ifEmpty { listOfNotNull(court.coverUrl) }
                    .ifEmpty { listOf("") }
                val pager = rememberPagerState { urls.size }
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(CpColors.SurfaceContainerLowest)) {
                    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                        CourtImage(urls[page], court.displayName(lang), Modifier.fillMaxSize())
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(
                                listOf(CpColors.Surface.copy(alpha = 0.6f), CpColors.Surface.copy(alpha = 0.2f), CpColors.Surface),
                            ),
                        ),
                    )
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = CpSpacing.page, vertical = CpSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BackButton(onBack)
                    }
                    if (urls.size > 1) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding(horizontal = CpSpacing.page, vertical = CpSpacing.md)
                                .clip(CpShapes.full).background(CpColors.SurfaceContainer)
                                .border(1.dp, CpColors.OutlineVariant, CpShapes.full)
                                .padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
                        ) {
                            LtrText("${pager.currentPage + 1} / ${urls.size}", CpTheme.type.monoSm, CpColors.OnSurface)
                        }
                    }
                }

                Column(
                    Modifier.padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
                ) {
                    // Name, area, maps
                    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                            Text(court.displayName(lang), style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface)
                            Text(
                                areaLabel(court.area) + " • " + court.displayAddress(lang),
                                style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                            )
                        }
                        CpButton(
                            stringResource(R.string.court_open_maps),
                            {
                                val lat = court.lat
                                val lng = court.lng
                                // Short Google links carry no coordinates: search by address instead.
                                if (lat != null && lng != null) Intents.openMaps(context, lat, lng)
                                else Intents.openMapsSearch(context, court.address)
                            },
                            Modifier.fillMaxWidth(), style = BtnStyle.Secondary, size = BtnSize.Sm,
                            icon = Icons.Outlined.LocationOn, iconTint = CpColors.Primary,
                        )
                    }

                    // Working hours + the court's phone (only when the server returns it)
                    val hoursLabel = workingHoursLabel(court)
                    val phone = court.phone
                    if (hoursLabel != null || phone != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                            if (hoursLabel != null) InfoTag(Icons.Outlined.Schedule, hoursLabel)
                            if (phone != null) {
                                Row(
                                    Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainer)
                                        .border(1.dp, CpColors.OutlineVariant, CpShapes.md)
                                        .clickable(role = Role.Button) { Intents.dial(context, phone) }
                                        .padding(horizontal = CpSpacing.md, vertical = CpSpacing.sm),
                                    horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Call, null, tint = CpColors.Primary, modifier = Modifier.size(20.dp))
                                    Text(
                                        stringResource(R.string.profile_phone), Modifier.weight(1f),
                                        style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                                    )
                                    LtrText(phone, CpTheme.type.monoSm, CpColors.OnSurface)
                                }
                            }
                        }
                    }

                    // Today's free slots
                    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.court_slots_today), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                            Text(
                                stringResource(R.string.price_per_hour, priceLabel(court.pricePerHour)),
                                style = CpTheme.type.titleMd, color = CpColors.Primary,
                            )
                        }
                        if (ui.todaySlots.isEmpty()) {
                            Text(stringResource(R.string.court_no_slots_today), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                        } else {
                            ui.todaySlots.chunked(4).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                    row.forEach { s ->
                                        Box(
                                            Modifier.weight(1f).clip(CpShapes.md).background(CpColors.SurfaceContainer)
                                                .border(1.dp, CpColors.OutlineVariant, CpShapes.md)
                                                .clickable(role = Role.Button) { onBook(court.id, ui.today.toString(), s.start.hour) }
                                                .padding(vertical = CpSpacing.sm, horizontal = CpSpacing.xs),
                                            contentAlignment = Alignment.Center,
                                        ) { LtrText(s.label, CpTheme.type.monoSm, CpColors.OnSurface) }
                                    }
                                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    // Cancellation policy (the server decides; the text just explains it)
                    CpCard(gap = CpSpacing.xs) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                            Icon(Icons.Outlined.Info, null, tint = CpColors.Primary, modifier = Modifier.size(20.dp))
                            Text(stringResource(R.string.court_policy_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                        }
                        Text(cancellationPolicyLabel(), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    }
                }
            }
            BottomBar {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.court_hour_price), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    Text(priceLabel(court.pricePerHour), style = CpTheme.type.headlineMd, color = CpColors.Primary)
                }
                CpButton(stringResource(R.string.court_pick_slot), { onBook(court.id, null, null) }, size = BtnSize.Md)
            }
        }
    }
}

/** Small read-only tag: icon + text. */
@Composable
private fun InfoTag(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(CpShapes.sm).background(CpColors.SurfaceContainerHigh)
            .border(1.dp, CpColors.OutlineVariant, CpShapes.sm)
            .padding(horizontal = CpSpacing.md, vertical = CpSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Icon(icon, null, tint = CpColors.Primary, modifier = Modifier.size(16.dp))
        Text(text, style = CpTheme.type.labelMd, color = CpColors.OnSurface)
    }
}

// ───────────────────────────── 6. Slot picker + confirm ─────────────────────────────

data class SlotPickerUi(
    /** Only used for the summary card; null while loading or when it failed (booking still works). */
    val court: Court? = null,
    val day: LocalDate,
    val slots: Load<List<Slot>> = Load.Loading,
    /** Start hour of the chosen slot (the route's slotId). */
    val selected: Int? = null,
) {
    val selectedSlot: Slot?
        get() = (slots as? Load.Ready)?.value?.firstOrNull { it.start.hour == selected && it.available }
}

@HiltViewModel
class SlotPickerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val courts: CourtRepository,
    private val bookings: BookingRepository,
    clock: AppClock,
) : CpViewModel() {
    private val route = savedState.toRoute<SlotPickerRoute>()
    private val courtId = route.courtId
    private val today = TimeUtils.today(clock.now())
    val days: List<LocalDate> = (0 until TimeUtils.BOOKING_DAYS_AHEAD).map { today.plusDays(it.toLong()) }

    // The server refuses past dates (422), so a preselected date outside the strip falls back to today.
    private val day = MutableStateFlow(
        route.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { it in days } ?: today,
    )
    private val selected = MutableStateFlow(route.slotId)
    private val court = MutableStateFlow<Load<Court>>(Load.Loading)
    private val slots = MutableStateFlow<Load<List<Slot>>>(Load.Loading)
    private var slotsJob: Job? = null

    private val _booked = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val booked: SharedFlow<Long> = _booked.asSharedFlow()

    val ui: StateFlow<SlotPickerUi> = combine(court, day, slots, selected) { c, d, s, sel ->
        SlotPickerUi((c as? Load.Ready)?.value, d, s, sel)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SlotPickerUi(day = day.value))

    init {
        loadCourt()
        loadSlots()
    }

    private fun loadCourt() {
        load(court) { courts.court(courtId) }
    }

    private fun loadSlots() {
        slotsJob?.cancel()
        slotsJob = load(slots) { courts.slots(courtId, day.value) }
    }

    fun retry() {
        loadCourt()
        loadSlots()
    }

    fun selectDay(d: LocalDate) {
        if (d == day.value) return
        day.value = d
        selected.value = null
        loadSlots()
    }

    fun selectSlot(hour: Int) {
        selected.value = hour
    }

    fun confirm() {
        val s = ui.value.selectedSlot ?: return
        action(
            "book",
            onError = { code ->
                // Somebody else got it first / it closed: refresh the grid so the user sees the real state.
                if (code == ErrorCode.SLOT_TAKEN || code == ErrorCode.SLOT_CLOSED || code == ErrorCode.SLOT_PAST) {
                    selected.value = null
                    loadSlots()
                }
            },
        ) {
            val booking = bookings.book(courtId, s.date, s.start, s.end)
            _booked.emit(booking.id)
        }
    }
}

@Composable
fun SlotPickerScreen(onBack: () -> Unit, onBooked: (Long) -> Unit, vm: SlotPickerViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    LaunchedEffect(vm) { vm.booked.collect(onBooked) }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.slot_title), onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
            ) {
                // Day strip (next 14 days)
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.slot_pick_day), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                    val listState = rememberLazyListState(initialFirstVisibleItemIndex = vm.days.indexOf(ui.day).coerceAtLeast(0))
                    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                        items(vm.days) { d -> DayCell(d, d == ui.day, lang) { vm.selectDay(d) } }
                    }
                }
                // Slots grid
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.slot_available), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                        Text(stringResource(R.string.slot_duration), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    }
                    when (val slots = ui.slots) {
                        Load.Loading -> LoadingState()
                        is Load.Failed -> ErrorState(slots.code, vm::retry)
                        is Load.Ready -> if (slots.value.isEmpty()) {
                            Text(stringResource(R.string.slot_none_day), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                        } else {
                            slots.value.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                    row.forEach { s ->
                                        SlotCell(s, s.start.hour == ui.selected, Modifier.weight(1f)) { vm.selectSlot(s.start.hour) }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            if (slots.value.none { it.available }) {
                                Text(stringResource(R.string.slot_none_day), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                            }
                        }
                    }
                }
                // Price summary + cash note
                val court = ui.court
                if (court != null) {
                    CpCard(gap = CpSpacing.md) {
                        Column {
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = CpSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                                    Text(court.displayName(lang), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                                    val sel = ui.selectedSlot
                                    Text(
                                        TimeUtils.fullDay(ui.day, lang) + " • " +
                                            (sel?.range ?: stringResource(R.string.slot_select_hint)),
                                        style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                                    )
                                }
                                Text(
                                    priceLabel(ui.selectedSlot?.price ?: court.pricePerHour),
                                    style = CpTheme.type.headlineMd, color = CpColors.Primary,
                                )
                            }
                            HDivider()
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                                .border(1.dp, CpColors.Primary.copy(alpha = 0.4f), CpShapes.md)
                                .padding(horizontal = CpSpacing.md, vertical = CpSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Payments, null, tint = CpColors.Primary, modifier = Modifier.size(20.dp))
                            Text(stringResource(R.string.slot_pay_cash), style = CpTheme.type.labelMd, color = CpColors.OnSurface)
                        }
                        Text(cancellationPolicyLabel(), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    }
                }
            }
            BottomBar {
                CpButton(
                    stringResource(R.string.slot_confirm), vm::confirm, Modifier.weight(1f),
                    enabled = ui.selectedSlot != null, loading = busy == "book",
                )
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, selected: Boolean, lang: AppLanguage, onClick: () -> Unit) {
    val bg = stateColor(if (selected) CpColors.Primary else CpColors.SurfaceContainer)
    Column(
        Modifier.width(68.dp).clip(CpShapes.md).background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, CpColors.OutlineVariant, CpShapes.md))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = CpSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
    ) {
        Text(
            if (lang == AppLanguage.AR) TimeUtils.dayName(date, lang) else TimeUtils.shortDayName(date, lang),
            style = CpTheme.type.labelSm, color = if (selected) CpColors.OnPrimary else CpColors.OnSurfaceVariant, maxLines = 1,
        )
        Text(TimeUtils.dd(date), style = CpTheme.type.monoTitle, color = if (selected) CpColors.OnPrimary else CpColors.OnSurface)
    }
}

@Composable
private fun SlotCell(slot: Slot, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val available = slot.available
    val bg = stateColor(
        when {
            selected && available -> CpColors.Primary
            available -> CpColors.SurfaceContainer
            else -> CpColors.SurfaceContainerLowest
        },
    )
    Row(
        modifier.clip(CpShapes.md).background(bg)
            .then(if (selected && available) Modifier else Modifier.border(1.dp, CpColors.OutlineVariant, CpShapes.md))
            .clickable(enabled = available, role = Role.Button, onClick = onClick)
            .padding(vertical = CpSpacing.md, horizontal = CpSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!available) Icon(Icons.Outlined.Lock, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(14.dp))
        LtrText(
            slot.label,
            CpTheme.type.monoSm.copy(textDecoration = if (available) null else TextDecoration.LineThrough),
            when {
                selected && available -> CpColors.OnPrimary
                available -> CpColors.OnSurface
                else -> CpColors.OnSurfaceVariant
            },
        )
    }
}
