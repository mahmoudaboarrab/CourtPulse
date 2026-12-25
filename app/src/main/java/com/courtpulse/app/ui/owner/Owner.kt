package com.courtpulse.app.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.toRoute
import com.courtpulse.app.R
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtEdit
import com.courtpulse.app.domain.CourtRules
import com.courtpulse.app.domain.Earnings
import com.courtpulse.app.domain.LAST_CLOSE_HOUR
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.isGoogleMapsLink
import com.courtpulse.app.domain.maxCloseHour
import com.courtpulse.app.ui.EditCourtRoute
import com.courtpulse.app.ui.OwnerBookingsRoute
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpDialog
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Intents
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.LocalNow
import com.courtpulse.app.ui.common.UiMessage
import com.courtpulse.app.ui.common.areaLabel
import com.courtpulse.app.ui.common.mapsUrl
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpChip
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.EmptyState
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.LoadingState
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.components.SegmentedTabs
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.player.BookingStatusBadge
import com.courtpulse.app.ui.player.FieldError
import com.courtpulse.app.ui.player.HourDropdown
import com.courtpulse.app.ui.player.PhotosEditor
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ───────────────────────────── Shared ─────────────────────────────

@Composable
private fun courtHeaderTitle(court: Court?): String {
    val lang = LocalAppLanguage.current
    return court?.let { it.displayName(lang) + " - " + areaLabel(it.area) }.orEmpty()
}

// ───────────────────────────── Owner dashboard ─────────────────────────────

data class OwnerDashboardData(
    /** All of the owner's courts (picker); [court] is the selected one. */
    val courts: List<Court>,
    val court: Court?,
    /** Bookings of the selected court only. */
    val bookings: List<Booking>,
)

@HiltViewModel
class OwnerDashboardViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val owner: OwnerRepository,
) : CpViewModel() {
    private val _data = MutableStateFlow<Load<OwnerDashboardData>>(Load.Loading)
    val data: StateFlow<Load<OwnerDashboardData>> = _data.asStateFlow()
    private var job: Job? = null

    /** Re-reads courts and bookings. Data already on screen stays there while it refreshes. */
    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            val old = _data.value
            if (old !is Load.Ready) _data.value = Load.Loading
            try {
                val courts = owner.myCourts()
                val wanted = savedState.get<Long>(KEY_COURT)
                val court = courts.firstOrNull { it.id == wanted } ?: courts.firstOrNull()
                val bookings = court?.let { owner.courtBookings(it.id) }.orEmpty()
                _data.value = Load.Ready(OwnerDashboardData(courts, court, bookings))
            } catch (e: CpException) {
                if (old is Load.Ready) message(UiMessage.Error(e.code)) else _data.value = Load.Failed(e.code)
            }
        }
    }

    fun remember(courtId: Long) {
        savedState[KEY_COURT] = courtId
    }

    fun select(courtId: Long) {
        remember(courtId)
        // The old court's numbers must not be shown under the new court's name.
        _data.value = Load.Loading
        refresh()
    }

    companion object {
        /** Saved-state key of the selected court; the add-court screen sets it to the new court on return. */
        const val KEY_COURT = "owner_selected_court"
    }
}

@Composable
fun OwnerDashboardScreen(
    onBookings: (courtId: Long) -> Unit,
    onEditCourt: (courtId: Long) -> Unit,
    onAddCourt: () -> Unit,
    vm: OwnerDashboardViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val load by vm.data.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val today = TimeUtils.today(LocalNow.current)
    // The add-court screen writes the new id into this back-stack entry (not into the ViewModel's handle).
    val entry = LocalViewModelStoreOwner.current as? NavBackStackEntry

    // Runs on first show and every time the owner comes back (after add / edit / delete).
    LifecycleResumeEffect(vm) {
        entry?.savedStateHandle?.remove<Long>(OwnerDashboardViewModel.KEY_COURT)?.let(vm::remember)
        vm.refresh()
        onPauseOrDispose {}
    }

    val data = (load as? Load.Ready)?.value
    Column(Modifier.fillMaxSize().background(CpColors.Surface).verticalScroll(rememberScrollState())) {
        TabHeader(stringResource(R.string.owner_dashboard), overline = courtHeaderTitle(data?.court).ifBlank { null })
        when (val l = load) {
            Load.Loading -> Column(Modifier.padding(horizontal = CpSpacing.page), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                repeat(3) { Skeleton(Modifier.fillMaxWidth().height(96.dp)) }
            }
            is Load.Failed -> ErrorState(l.code, vm::refresh)
            is Load.Ready -> {
                val court = l.value.court
                if (court == null) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = CpSpacing.page),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
                    ) {
                        EmptyState(Icons.Outlined.Stadium, stringResource(R.string.owner_no_court_title), stringResource(R.string.owner_no_court_body))
                        CpButton(stringResource(R.string.owner_no_court_add), onAddCourt, icon = Icons.Outlined.Add)
                    }
                } else {
                    Column(
                        Modifier.padding(start = CpSpacing.page, end = CpSpacing.page, bottom = CpSpacing.xl),
                        verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
                    ) {
                        if (l.value.courts.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                                items(l.value.courts, key = { it.id }) { c ->
                                    CpChip(c.displayName(lang), c.id == court.id, { vm.select(c.id) })
                                }
                            }
                        }

                        // The court number is the owner's login number.
                        court.phone?.let { phone ->
                            CpCard {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                                    IconTile(Icons.Outlined.Call, CpColors.Primary, shape = CpShapes.md)
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.owner_court_phone), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                                        LtrText(phone, CpTheme.type.monoTitle, CpColors.OnSurface)
                                    }
                                }
                            }
                        }

                        val s = Earnings.stats(l.value.bookings)
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                            StatCard(stringResource(R.string.owner_stat_total), s.total.toString(), Icons.Outlined.CalendarMonth, CpColors.Primary, Modifier.weight(1f))
                            StatCard(stringResource(R.string.owner_stat_attended), s.attended.toString(), Icons.Outlined.HowToReg, CpColors.Primary, Modifier.weight(1f))
                        }
                        StatCard(stringResource(R.string.owner_stat_earnings), priceLabel(s.earnings), Icons.Outlined.Payments, CpColors.Primary, Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                            StatCard(stringResource(R.string.owner_stat_pending), s.pending.toString(), Icons.Outlined.HourglassTop, CpColors.Warning, Modifier.weight(1f))
                            StatCard(stringResource(R.string.owner_stat_cancelled), s.cancelled.toString(), Icons.Outlined.EventBusy, CpColors.OnSurfaceVariant, Modifier.weight(1f))
                        }

                        Text(stringResource(R.string.owner_actions), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                        ActionRow(Icons.Outlined.CalendarMonth, stringResource(R.string.owner_action_bookings), stringResource(R.string.owner_action_bookings_body)) { onBookings(court.id) }
                        ActionRow(Icons.Outlined.EditNote, stringResource(R.string.owner_action_edit), stringResource(R.string.owner_action_edit_body)) { onEditCourt(court.id) }
                        ActionRow(Icons.Outlined.Add, stringResource(R.string.owner_action_add), stringResource(R.string.owner_action_add_body), onAddCourt)

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.owner_today), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                            Text(
                                stringResource(R.string.owner_view_all), style = CpTheme.type.labelMd, color = CpColors.Primary,
                                modifier = Modifier.clip(CpShapes.sm).clickable { onBookings(court.id) }.padding(CpSpacing.xs),
                            )
                        }
                        val todays = l.value.bookings
                            .filter { it.date == today && it.status != BookingStatus.CANCELLED && it.status != BookingStatus.EXPIRED }
                            .sortedBy { it.startAt }
                        if (todays.isEmpty()) {
                            Text(stringResource(R.string.owner_today_empty), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                        } else {
                            CpCard(padding = PaddingValues(0.dp), gap = 0.dp) {
                                todays.forEachIndexed { i, b ->
                                    if (i > 0) HDivider()
                                    Row(
                                        Modifier.fillMaxWidth().clickable { onBookings(court.id) }.padding(CpSpacing.md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
                                    ) {
                                        LtrText(b.timeRange, CpTheme.type.monoSm, CpColors.Primary)
                                        Text(
                                            b.playerName.orEmpty(), style = CpTheme.type.labelLg, color = CpColors.OnSurface,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                                        )
                                        BookingStatusBadge(b.status)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: ImageVector, tint: Color, modifier: Modifier) {
    CpCard(modifier, gap = CpSpacing.sm) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LtrText(value, CpTheme.type.monoStat, CpColors.OnSurface)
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

// ───────────────────────────── Owner bookings ─────────────────────────────

data class OwnerBookingsData(val court: Court, val bookings: List<Booking>)

/**
 * Read-only list: the backend has no attended / no-show routes, so there are no action buttons
 * and nothing is decided on the device.
 */
@HiltViewModel
class OwnerBookingsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val owner: OwnerRepository,
) : CpViewModel() {
    private val courtId = savedState.toRoute<OwnerBookingsRoute>().courtId
    private val _data = MutableStateFlow<Load<OwnerBookingsData>>(Load.Loading)
    val data: StateFlow<Load<OwnerBookingsData>> = _data.asStateFlow()
    private var job: Job? = null

    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            val old = _data.value
            if (old !is Load.Ready) _data.value = Load.Loading
            try {
                _data.value = Load.Ready(OwnerBookingsData(owner.myCourt(courtId), owner.courtBookings(courtId)))
            } catch (e: CpException) {
                if (old is Load.Ready) message(UiMessage.Error(e.code)) else _data.value = Load.Failed(e.code)
            }
        }
    }
}

@Composable
fun OwnerBookingsScreen(onBack: () -> Unit, vm: OwnerBookingsViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val load by vm.data.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val today = TimeUtils.today(LocalNow.current)
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LifecycleResumeEffect(vm) {
        vm.refresh()
        onPauseOrDispose {}
    }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            val court = (load as? Load.Ready)?.value?.court
            ScreenHeader(courtHeaderTitle(court).ifBlank { stringResource(R.string.owner_action_bookings) }, onBack)
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = CpSpacing.page, end = CpSpacing.page, top = CpSpacing.lg, bottom = CpSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.md),
            ) {
                item {
                    SegmentedTabs(
                        listOf(stringResource(R.string.owner_tab_today), stringResource(R.string.owner_tab_upcoming), stringResource(R.string.owner_tab_past)),
                        tab, { tab = it },
                    )
                }
                when (val l = load) {
                    Load.Loading -> items(3) { Skeleton(Modifier.fillMaxWidth().height(150.dp)) }
                    is Load.Failed -> item { ErrorState(l.code, vm::refresh) }
                    is Load.Ready -> {
                        val filtered = l.value.bookings
                            .filter {
                                when (tab) {
                                    0 -> it.date == today
                                    1 -> it.date > today
                                    else -> it.date < today
                                }
                            }
                            .sortedBy { it.startAt }
                        val list = if (tab == 2) filtered.asReversed() else filtered
                        if (list.isEmpty()) {
                            item { EmptyState(Icons.Outlined.CalendarMonth, stringResource(R.string.owner_bookings_empty)) }
                        } else {
                            list.groupBy { it.date }.forEach { (date, dayList) ->
                                item(key = "h$date") {
                                    val label = TimeUtils.fullDay(date, lang)
                                    Text(
                                        if (date == today) stringResource(R.string.owner_day_today, label) else label,
                                        style = CpTheme.type.titleMd, color = CpColors.OnSurface,
                                    )
                                }
                                items(dayList, key = { it.id }) { OwnerBookingCard(it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerBookingCard(b: Booking) {
    val context = LocalContext.current
    CpCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(b.playerName.orEmpty(), style = CpTheme.type.titleMd, color = CpColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                b.playerPhone?.let { LtrText(it, CpTheme.type.monoSm, CpColors.OnSurfaceVariant) }
            }
            BookingStatusBadge(b.status)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            LtrText(b.timeRange, CpTheme.type.monoTitle, CpColors.Primary)
            Text(priceLabel(b.price), style = CpTheme.type.labelLg, color = CpColors.OnSurface)
        }
        val holdUntil = b.expiresAt
        if (b.status == BookingStatus.PENDING && holdUntil != null) {
            Text(stringResource(R.string.pending_until, TimeUtils.clockLabel(holdUntil)), style = CpTheme.type.bodySm, color = CpColors.Warning)
        }
        b.playerPhone?.let { phone ->
            CpButton(
                stringResource(R.string.owner_call_player), { Intents.dial(context, phone) }, Modifier.fillMaxWidth(),
                style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.Call, iconTint = CpColors.Primary,
            )
        }
    }
}

// ───────────────────────────── Edit court ─────────────────────────────

data class EditCourtForm(
    val name: String,
    val mapsLink: String,
    val price: String,
    val openHour: Int,
    val closeHour: Int,
    /** Values as loaded: only real changes are sent. */
    val initialMapsLink: String,
    val initialOpenHour: Int,
    val initialCloseHour: Int,
    val showErrors: Boolean = false,
) {
    val priceInt: Int? get() = price.toIntOrNull()?.takeIf { CourtRules.isValidPrice(it) }
    val nameError get() = name.isBlank()
    val mapsChanged get() = mapsLink != initialMapsLink
    val mapsError get() = mapsChanged && !isGoogleMapsLink(mapsLink)
    val hoursChanged get() = openHour != initialOpenHour || closeHour != initialCloseHour
    val valid get() = !nameError && priceInt != null && !mapsError

    companion object {
        fun from(court: Court): EditCourtForm {
            val link = if (court.lat != null && court.lng != null) mapsUrl(court.lat, court.lng) else ""
            val open = (court.hours?.openHour ?: 16).coerceIn(0, LAST_CLOSE_HOUR - 1)
            val close = (court.hours?.closeHour ?: LAST_CLOSE_HOUR).coerceIn(open + 1, LAST_CLOSE_HOUR)
            return EditCourtForm(court.name, link, court.pricePerHour.toString(), open, close, link, open, close)
        }
    }
}

@HiltViewModel
class EditCourtViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val owner: OwnerRepository,
) : CpViewModel() {
    private val courtId = savedState.toRoute<EditCourtRoute>().courtId
    private val _court = MutableStateFlow<Load<Court>>(Load.Loading)
    val court: StateFlow<Load<Court>> = _court.asStateFlow()
    private val _form = MutableStateFlow<EditCourtForm?>(null)
    val form: StateFlow<EditCourtForm?> = _form.asStateFlow()
    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()
    private val _deleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val deleted: SharedFlow<Unit> = _deleted.asSharedFlow()

    init {
        retry()
    }

    fun retry() {
        load(_court) {
            owner.myCourt(courtId).also { if (_form.value == null) _form.value = EditCourtForm.from(it) }
        }
    }

    fun update(f: (EditCourtForm) -> EditCourtForm) = _form.update { it?.let(f) }
    fun setOpen(h: Int) = update { it.copy(openHour = h, closeHour = it.closeHour.coerceIn(h + 1, maxCloseHour(h))) }
    fun setClose(h: Int) = update { it.copy(closeHour = h.coerceIn(it.openHour + 1, maxCloseHour(it.openHour))) }

    // Photos are saved at once (upload / delete / set-cover routes), not with the "save" button.

    fun addPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        action("photos") {
            // Reload even after a failure: some photos may already be on the server.
            try {
                owner.addPhotos(courtId, uris)
            } finally {
                reloadCourt()
            }
        }
    }

    fun removePhoto(url: String) {
        val id = photoId(url) ?: return
        action("photos") {
            owner.removePhoto(courtId, id)
            reloadCourt()
        }
    }

    fun setCover(url: String) {
        val id = photoId(url) ?: return
        action("photos") {
            owner.setCoverPhoto(courtId, id)
            reloadCourt()
            toast(R.string.edit_cover_set)
        }
    }

    private fun photoId(url: String): Long? =
        (_court.value as? Load.Ready)?.value?.photos?.firstOrNull { it.url == url }?.id

    /** Keeps the current screen (and what the owner typed) when the reload fails. */
    private suspend fun reloadCourt() {
        try {
            _court.value = Load.Ready(owner.myCourt(courtId))
        } catch (e: CpException) {
            message(UiMessage.Error(e.code))
        }
    }

    /** The server answers 409 while the court still has upcoming bookings. */
    fun delete() = action("delete") {
        owner.deleteCourt(courtId)
        toast(R.string.edit_deleted)
        _deleted.emit(Unit)
    }

    fun save() {
        val f = _form.value ?: return
        val price = f.priceInt
        if (!f.valid || price == null) {
            update { it.copy(showErrors = true) }
            toast(R.string.err_validation)
            return
        }
        action("save") {
            owner.updateCourt(
                courtId,
                CourtEdit(
                    name = f.name.trim(),
                    // Blank = keep the coordinates the server already has.
                    mapsLink = if (f.mapsChanged) f.mapsLink.trim() else "",
                    pricePerHour = price,
                    openHour = f.openHour.takeIf { f.hoursChanged },
                    closeHour = f.closeHour.takeIf { f.hoursChanged },
                ),
            )
            toast(R.string.edit_saved)
            _saved.emit(Unit)
        }
    }
}

@Composable
fun EditCourtScreen(onBack: () -> Unit, onDeleted: () -> Unit, vm: EditCourtViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val load by vm.court.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(vm) { vm.saved.collect { onBack() } }
    LaunchedEffect(vm) { vm.deleted.collect { onDeleted() } }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.edit_title), onBack)
            val l = load
            if (l is Load.Failed) {
                ErrorState(l.code, vm::retry)
                return@Column
            }
            val court = (l as? Load.Ready)?.value
            val f = form
            if (court == null || f == null) {
                LoadingState()
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                // Cover first: PhotosEditor marks the first photo as the cover.
                PhotosEditor(
                    court.photos.sortedByDescending { it.isCover }.map { it.url },
                    false, vm::addPhotos, vm::removePhoto, onSetCover = vm::setCover,
                )
                if (busy == "photos") LinearProgressIndicator(Modifier.fillMaxWidth(), color = CpColors.Primary)
                CpTextField(
                    f.name, { v -> vm.update { it.copy(name = v.take(60)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_court_name), isError = f.showErrors && f.nameError,
                )
                CpTextField(
                    f.mapsLink, { v -> vm.update { it.copy(mapsLink = v.trim().take(600)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.edit_maps), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), isError = f.showErrors && f.mapsError,
                )
                if (f.showErrors && f.mapsError) FieldError(stringResource(R.string.apply_maps_error))
                // Read-only: the court number is the owner's account number.
                court.phone?.let {
                    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                        Text(stringResource(R.string.owner_court_phone), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                        LtrText(it, CpTheme.type.monoTitle, CpColors.OnSurface)
                        Text(stringResource(R.string.edit_phone_note), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                    }
                }
                CpTextField(
                    f.price, { v -> vm.update { it.copy(price = v.filter(Char::isDigit).take(5)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_price), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = f.showErrors && f.priceInt == null,
                )
                if (f.showErrors && f.priceInt == null) FieldError(stringResource(R.string.apply_price_error))
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.apply_hours), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        HourDropdown(stringResource(R.string.apply_open_at), f.openHour, (0 until LAST_CLOSE_HOUR).toList(), Modifier.weight(1f), vm::setOpen)
                        HourDropdown(
                            stringResource(R.string.apply_close_at), f.closeHour, ((f.openHour + 1)..maxCloseHour(f.openHour)).toList(),
                            Modifier.weight(1f), vm::setClose,
                        )
                    }
                }
                CpButton(
                    stringResource(R.string.edit_delete), { confirmDelete = true }, Modifier.fillMaxWidth(),
                    style = BtnStyle.OutlineDanger, loading = busy == "delete",
                )
            }
            BottomBar {
                CpButton(stringResource(R.string.edit_save), vm::save, Modifier.weight(1f), loading = busy == "save")
            }
        }
    }

    if (confirmDelete) {
        CpDialog(stringResource(R.string.edit_delete_title), { confirmDelete = false }, body = stringResource(R.string.edit_delete_body)) {
            CpButton(
                stringResource(R.string.edit_delete_confirm), { confirmDelete = false; vm.delete() }, Modifier.fillMaxWidth(),
                style = BtnStyle.Danger,
            )
            CpButton(stringResource(R.string.action_cancel), { confirmDelete = false }, Modifier.fillMaxWidth(), style = BtnStyle.Secondary)
        }
    }
}
