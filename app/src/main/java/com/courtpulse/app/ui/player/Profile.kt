package com.courtpulse.app.ui.player

import kotlinx.coroutines.flow.map
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbIncandescent
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.R
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.ApplicationForm
import com.courtpulse.app.domain.ApplicationRepository
import com.courtpulse.app.domain.ApplicationStatus
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.NoShowRepository
import com.courtpulse.app.domain.OwnerApplication
import com.courtpulse.app.domain.Surface
import com.courtpulse.app.domain.User
import com.courtpulse.app.domain.isGoogleMapsLink
import com.courtpulse.app.domain.maxCloseHour
import com.courtpulse.app.domain.normalizeEgyptianMobile
import com.courtpulse.app.domain.workingHoursText
import com.courtpulse.app.data.fake.parseWorkingHours
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpBottomSheet
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.Loader
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.map
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.common.surfaceLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpChip
import com.courtpulse.app.ui.components.CpIconButton
import com.courtpulse.app.ui.components.CpSwitch
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.EmptyState
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.InfoCell
import com.courtpulse.app.ui.components.LoadingState
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ───────────────────────────── 12. Favorites ─────────────────────────────

@HiltViewModel
class FavoritesViewModel @Inject constructor(private val courts: CourtRepository) : CpViewModel() {
    private val loader = Loader(viewModelScope) { courts.refresh() }
    val ui: StateFlow<Load<List<Court>>> = combine(loader.state, courts.observeFavorites()) { l, list -> l.map { list } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun retry() = loader.reload()
}

@Composable
fun FavoritesScreen(onCourt: (Long) -> Unit, onBook: (Long) -> Unit, onExplore: () -> Unit, vm: FavoritesViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().background(CpColors.Surface),
        contentPadding = PaddingValues(bottom = CpSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
    ) {
        item { TabHeader(stringResource(R.string.tab_favorites)) }
        when (val load = ui) {
            Load.Loading -> items(2) { Skeleton(Modifier.padding(horizontal = CpSpacing.page).fillMaxWidth().height(240.dp)) }
            Load.Failed -> item { ErrorState(vm::retry) }
            is Load.Ready -> if (load.value.isEmpty()) {
                item {
                    EmptyState(Icons.Outlined.FavoriteBorder, stringResource(R.string.favorites_empty_title), stringResource(R.string.favorites_empty_body)) {
                        CpButton(stringResource(R.string.action_explore), onExplore, size = BtnSize.Sm)
                    }
                }
            } else {
                items(load.value, key = { it.id }) { c ->
                    CourtCard(c, onClick = { onCourt(c.id) }, onBook = { onBook(c.id) }, modifier = Modifier.padding(horizontal = CpSpacing.page))
                }
            }
        }
    }
}

// ───────────────────────────── 13. Player profile ─────────────────────────────

data class ProfileUi(val user: User? = null, val application: OwnerApplication? = null, val strikes: Int = 0)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    apps: ApplicationRepository,
    noShows: NoShowRepository,
) : CpViewModel() {
    val ui: StateFlow<ProfileUi> = combine(auth.currentUser, apps.observeMine(), noShows.observeMyStrikes()) { u, a, s ->
        ProfileUi(u, a, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUi())
}

@Composable
fun ProfileScreen(
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit,
    onApply: () -> Unit,
    onApplicationStatus: () -> Unit,
    onOwnerArea: () -> Unit,
    onTerms: () -> Unit,
    onDevTools: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val user = ui.user

    Column(Modifier.fillMaxSize().background(CpColors.Surface).verticalScroll(rememberScrollState())) {
        TabHeader(stringResource(R.string.tab_profile))
        Column(
            Modifier.padding(start = CpSpacing.page, end = CpSpacing.page, bottom = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            // Header card: avatar + name + email + phone (read-only, no editing)
            CpCard {
                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(CpColors.SurfaceContainerHigh)
                            .border(2.dp, CpColors.Primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val initial = user?.name?.trim()?.firstOrNull()?.uppercase()
                        if (initial != null) Text(initial, style = CpTheme.type.headlineMd, color = CpColors.Primary)
                        else Icon(Icons.Outlined.Person, null, tint = CpColors.Primary, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                        Text(user?.name.orEmpty(), style = CpTheme.type.headlineMd, color = CpColors.OnSurface, maxLines = 1)
                        LtrText(user?.email.orEmpty(), CpTheme.type.monoSm, CpColors.OnSurfaceVariant)
                        user?.phone?.let { LtrText(it, CpTheme.type.monoSm, CpColors.OnSurfaceVariant) }
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                            if (user?.isOwner != true) CpBadge(stringResource(R.string.profile_badge_player), style = CpTheme.type.labelSm)
                            if (user?.isOwner == true) CpBadge(stringResource(R.string.profile_badge_owner), style = CpTheme.type.labelSm)
                            if (user?.isAdmin == true) CpBadge(stringResource(R.string.profile_badge_admin), style = CpTheme.type.labelSm, content = CpColors.Warning)
                        }
                    }
                }
            }

            // CTA: register court / application status / owner area
            OwnerCta(user, ui.application, onApply, onApplicationStatus, onOwnerArea)

            if (ui.strikes > 0 && user?.isOwner != true) {
                Row(
                    Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.Warning.copy(alpha = 0.08f))
                        .border(1.dp, CpColors.Warning.copy(alpha = 0.4f), CpShapes.md).padding(CpSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.WarningAmber, null, tint = CpColors.Warning, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.profile_strikes), style = CpTheme.type.labelLg, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
                    LtrText("${ui.strikes}/${TimeUtils.MAX_STRIKES}", CpTheme.type.monoSm, CpColors.Warning)
                }
            }

            // Settings
            Text(stringResource(R.string.profile_settings), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
            CpCard(padding = PaddingValues(0.dp), gap = 0.dp) {
                SettingsRow(Icons.Outlined.Language, stringResource(R.string.profile_language), onToggleLanguage) {
                    CpBadge(stringResource(R.string.lang_toggle), content = CpColors.Primary)
                }
                HDivider()
                SettingsRow(Icons.Outlined.Description, stringResource(R.string.action_terms), onTerms) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(20.dp))
                }
                if (BuildConfig.DEBUG) {
                    HDivider()
                    SettingsRow(Icons.Outlined.Terminal, stringResource(R.string.dev_tools), onDevTools) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            CpButton(
                stringResource(R.string.action_logout), onLogout, Modifier.fillMaxWidth(), style = BtnStyle.OutlineDanger,
                icon = Icons.AutoMirrored.Outlined.Logout,
            )
        }
    }
}

@Composable
private fun OwnerCta(
    user: User?,
    app: OwnerApplication?,
    onApply: () -> Unit,
    onStatus: () -> Unit,
    onOwner: () -> Unit,
) {
    val (title, body, button, click) = when {
        user?.isOwner == true -> Quad4(
            stringResource(R.string.profile_owner_title), stringResource(R.string.profile_owner_body),
            stringResource(R.string.profile_owner_button), onOwner,
        )
        app?.status == ApplicationStatus.PENDING -> Quad4(
            stringResource(R.string.app_pending_title), stringResource(R.string.profile_cta_pending_body),
            stringResource(R.string.profile_cta_view), onStatus,
        )
        app?.status == ApplicationStatus.REJECTED -> Quad4(
            stringResource(R.string.app_rejected_title), stringResource(R.string.profile_cta_rejected_body),
            stringResource(R.string.profile_cta_view), onStatus,
        )
        else -> Quad4(
            stringResource(R.string.profile_cta_title), stringResource(R.string.profile_cta_body),
            stringResource(R.string.profile_cta_button), onApply,
        )
    }
    CpCard(border = CpColors.Primary.copy(alpha = 0.4f), onClick = click) {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Outlined.Stadium, CpColors.Primary, size = 48.dp, iconSize = 26.dp, shape = CpShapes.md)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(title, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                Text(body, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
        }
        CpButton(button, click, style = BtnStyle.Primary, size = BtnSize.Sm)
    }
}

private data class Quad4(val a: String, val b: String, val c: String, val d: () -> Unit)

@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = CpSpacing.lg, vertical = CpSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = CpColors.Primary, modifier = Modifier.size(22.dp))
        Text(label, style = CpTheme.type.labelLg, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
        trailing()
    }
}

// ───────────────────────────── 14. Apply-as-owner form ─────────────────────────────

data class ApplyForm(
    val courtName: String = "",
    val address: String = "",
    val mapsLink: String = "",
    val surface: Surface = Surface.ARTIFICIAL,
    val price: String = "250",
    /** Slot ids: close > 24 means after midnight (16 -> 26 = 16:00 - 02:00). */
    val openHour: Int = 16,
    val closeHour: Int = 26,
    val light: Boolean = true,
    val shower: Boolean = false,
    val parking: Boolean = false,
    val cafeteria: Boolean = false,
    val photos: List<String> = emptyList(),
    val showErrors: Boolean = false,
    /** Only asked when the account has no mobile yet (sign-up no longer collects one). */
    val phone: String = "",
) {
    val priceInt: Int? get() = price.toIntOrNull()?.takeIf { it > 0 }
    val nameError get() = courtName.isBlank()
    val addressError get() = address.isBlank()
    val mapsError get() = !isGoogleMapsLink(mapsLink)
    val priceError get() = priceInt == null
    val photosError get() = photos.size !in 3..5
    val valid get() = !nameError && !addressError && !mapsError && !priceError && !photosError
}

@HiltViewModel
class ApplyViewModel @Inject constructor(private val apps: ApplicationRepository, private val auth: AuthRepository) : CpViewModel() {
    /** Court phone = account phone: shown read-only, the repository takes it on submit. */
    val accountPhone: StateFlow<String?> = auth.currentUser.map { it?.phone }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _form = MutableStateFlow(ApplyForm())
    val form: StateFlow<ApplyForm> = _form.asStateFlow()
    private val _submitted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val submitted: SharedFlow<Unit> = _submitted.asSharedFlow()

    init {
        // "تعديل وإعادة الإرسال": prefill from the rejected application.
        viewModelScope.launch {
            val a = apps.observeMine().first() ?: return@launch
            if (a.status != ApplicationStatus.REJECTED) return@launch
            val hours = parseWorkingHours(a.workingHours) ?: (16 to 26)
            _form.value = ApplyForm(
                a.courtName, a.address, a.mapsLink, a.surface, a.pricePerHour.toString(), hours.first, hours.second,
                a.hasLight, a.hasShower, a.hasParking, a.hasCafeteria, a.photos,
            )
        }
    }

    fun update(f: (ApplyForm) -> ApplyForm) = _form.update(f)

    /** Changing the opening hour keeps the closing hour valid (after opening, max 24h / 06:00 next day). */
    fun setOpen(h: Int) = _form.update { it.copy(openHour = h, closeHour = it.closeHour.coerceIn(h + 1, maxCloseHour(h))) }
    fun setClose(h: Int) = _form.update { it.copy(closeHour = h.coerceIn(it.openHour + 1, maxCloseHour(it.openHour))) }

    fun addPhotos(uris: List<String>) = _form.update { it.copy(photos = (it.photos + uris).distinct().take(5)) }
    fun removePhoto(p: String) = _form.update { it.copy(photos = it.photos - p) }
    fun samplePhotos() = addPhotos(listOf("court_1_1", "court_2_2", "court_3_3"))

    fun submit() {
        val f = _form.value
        // The court number is the account mobile: accounts without one add it here first.
        val needsPhone = accountPhone.value.isNullOrBlank()
        val phoneError = needsPhone && com.courtpulse.app.domain.normalizeEgyptianMobile(f.phone) == null
        if (!f.valid || phoneError) {
            _form.update { it.copy(showErrors = true) }
            toast(if (f.photosError) R.string.apply_err_photos else R.string.err_validation)
            return
        }
        action("submit") {
            if (needsPhone) auth.updatePhone(f.phone)
            apps.submit(
                ApplicationForm(
                    f.courtName.trim(), f.address.trim(), f.mapsLink.trim(), f.surface, f.priceInt!!,
                    workingHoursText(f.openHour, f.closeHour), f.light, f.shower, f.parking, f.cafeteria, f.photos,
                ),
            )
            toast(R.string.apply_submitted)
            _submitted.emit(Unit)
        }
    }
}

@Composable
fun ApplyScreen(onBack: () -> Unit, onSubmitted: () -> Unit, vm: ApplyViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val f by vm.form.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val accountPhone by vm.accountPhone.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.submitted.collect { onSubmitted() } }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.apply_title), onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                PhotosEditor(f.photos, f.showErrors && f.photosError, vm::addPhotos, vm::removePhoto, vm::samplePhotos)
                CpTextField(
                    f.courtName, { v -> vm.update { it.copy(courtName = v.take(60)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_court_name), placeholder = stringResource(R.string.apply_court_name_ph),
                    isError = f.showErrors && f.nameError,
                )
                CpTextField(
                    f.address, { v -> vm.update { it.copy(address = v.take(150)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_address), placeholder = stringResource(R.string.apply_address_ph),
                    isError = f.showErrors && f.addressError,
                )
                CpTextField(
                    f.mapsLink, { v -> vm.update { it.copy(mapsLink = v.trim().take(600)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_maps_label),
                    placeholder = stringResource(R.string.apply_maps_ph), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), isError = f.showErrors && f.mapsError,
                )
                if (f.showErrors && f.mapsError) FieldError(stringResource(R.string.apply_maps_error))
                // The court number is the owner's account number; asked here only if the account has none.
                if (accountPhone.isNullOrBlank()) {
                    val phoneErr = f.showErrors && com.courtpulse.app.domain.normalizeEgyptianMobile(f.phone) == null
                    CpTextField(
                        f.phone, { v -> vm.update { it.copy(phone = v.filter { c -> c.isDigit() || c == '+' }.take(15)) } },
                        Modifier.fillMaxWidth(), label = stringResource(R.string.apply_phone), placeholder = "01012345678",
                        ltr = true, mono = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = phoneErr,
                    )
                    if (phoneErr) FieldError(stringResource(R.string.apply_phone_error))
                } else {
                    Text(
                        stringResource(R.string.apply_phone_note, accountPhone.orEmpty()),
                        style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                    )
                }
                SurfacePicker(f.surface) { s -> vm.update { it.copy(surface = s) } }
                CpTextField(
                    f.price, { v -> vm.update { it.copy(price = v.filter(Char::isDigit).take(5)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_price), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = f.showErrors && f.priceError,
                )
                if (f.showErrors && f.priceError) FieldError(stringResource(R.string.apply_price_error))
                Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(stringResource(R.string.apply_hours), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        HourDropdown(stringResource(R.string.apply_open_at), f.openHour, (0..23).toList(), Modifier.weight(1f), vm::setOpen)
                        HourDropdown(
                            stringResource(R.string.apply_close_at), f.closeHour, ((f.openHour + 1)..maxCloseHour(f.openHour)).toList(),
                            Modifier.weight(1f), vm::setClose,
                        )
                    }
                }
                AmenitiesEditor(
                    f.light, f.shower, f.parking, f.cafeteria,
                    onLight = { v -> vm.update { it.copy(light = v) } },
                    onShower = { v -> vm.update { it.copy(shower = v) } },
                    onParking = { v -> vm.update { it.copy(parking = v) } },
                    onCafeteria = { v -> vm.update { it.copy(cafeteria = v) } },
                )
            }
            BottomBar {
                CpButton(stringResource(R.string.apply_submit), vm::submit, Modifier.weight(1f), loading = busy == "submit")
            }
        }
    }
}

/** Dashed "ارفع 3 إلى 5 صور" box + thumbnails. Uses the system photo picker and keeps URI permission. */
@Composable
fun PhotosEditor(
    photos: List<String>,
    error: Boolean,
    onAdd: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    onSample: () -> Unit,
) {
    val context = LocalContext.current
    val remaining = (5 - photos.size).coerceAtLeast(0)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris: List<Uri> ->
        uris.forEach { u ->
            runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        onAdd(uris.take(remaining).map { it.toString() })
    }
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.apply_photos), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
            LtrText("${photos.size}/5", CpTheme.type.monoSm, if (photos.size in 3..5) CpColors.Primary else CpColors.OnSurfaceVariant)
        }
        val borderColor = if (error) CpColors.Error else CpColors.Outline
        Column(
            Modifier.fillMaxWidth().clip(CpShapes.lg).background(CpColors.SurfaceContainer)
                .drawBehind {
                    drawRoundRect(
                        borderColor, cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
                    )
                }
                .clickable(enabled = remaining > 0, role = Role.Button) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .padding(CpSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CpSpacing.sm),
        ) {
            IconTile(Icons.Outlined.AddAPhoto, CpColors.Primary, size = 48.dp, iconSize = 24.dp)
            Text(stringResource(R.string.apply_photos_hint), style = CpTheme.type.labelLg, color = CpColors.OnSurface, textAlign = TextAlign.Center)
            Text(stringResource(R.string.apply_add_photo), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
        }
        if (photos.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                photos.forEach { p ->
                    Box(Modifier.size(88.dp)) {
                        CourtImage(p, null, Modifier.size(88.dp).clip(CpShapes.md))
                        CpIconButton(
                            Icons.Outlined.Close, stringResource(R.string.cd_remove_photo), { onRemove(p) },
                            Modifier.align(Alignment.TopEnd).padding(4.dp), size = 26.dp, iconSize = 16.dp,
                            container = CpColors.Surface.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
        if (BuildConfig.DEBUG && photos.size < 3) {
            CpButton(stringResource(R.string.apply_sample_photos), onSample, style = BtnStyle.Muted, size = BtnSize.Sm)
        }
    }
}

@Composable
fun FieldError(text: String) {
    Text(text, style = CpTheme.type.bodySm, color = CpColors.Error, modifier = Modifier.padding(horizontal = CpSpacing.xs))
}

/** Read-only field that opens a list of hours; ids >= 24 are after midnight and marked "next day". */
@Composable
fun HourDropdown(label: String, hour: Int, options: List<Int>, modifier: Modifier, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val nextDay = stringResource(R.string.apply_next_day)
    val text: (Int) -> String = { h -> TimeUtils.hourLabel(h) + if (h >= 24) " ($nextDay)" else "" }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
        Text(label, style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
        Box {
            Row(
                Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.SurfaceContainerHigh)
                    .border(1.dp, if (expanded) CpColors.Primary else CpColors.Outline, CpShapes.md)
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .padding(horizontal = CpSpacing.md, vertical = CpSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs),
            ) {
                LtrText(text(hour), CpTheme.type.labelLg, CpColors.OnSurface, Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            DropdownMenu(expanded, { expanded = false }, Modifier.heightIn(max = 320.dp)) {
                options.forEach { h ->
                    DropdownMenuItem(
                        text = { LtrText(text(h), CpTheme.type.labelLg, if (h == hour) CpColors.Primary else CpColors.OnSurface) },
                        onClick = {
                            expanded = false
                            onSelect(h)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun SurfacePicker(selected: Surface, onSelect: (Surface) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
        Text(stringResource(R.string.apply_surface), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
            Surface.entries.forEach { s -> CpChip(surfaceLabel(s), s == selected, { onSelect(s) }) }
        }
    }
}

@Composable
fun AmenitiesEditor(
    light: Boolean,
    shower: Boolean,
    parking: Boolean,
    cafeteria: Boolean,
    onLight: (Boolean) -> Unit,
    onShower: (Boolean) -> Unit,
    onParking: (Boolean) -> Unit,
    onCafeteria: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
        Text(stringResource(R.string.apply_amenities), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
        CpCard(padding = PaddingValues(horizontal = CpSpacing.lg, vertical = CpSpacing.xs), gap = 0.dp) {
            AmenityToggle(Icons.Outlined.WbIncandescent, stringResource(R.string.amenity_light), light, onLight)
            HDivider()
            AmenityToggle(Icons.Outlined.Shower, stringResource(R.string.amenity_shower), shower, onShower)
            HDivider()
            AmenityToggle(Icons.Outlined.LocalParking, stringResource(R.string.amenity_parking), parking, onParking)
            HDivider()
            AmenityToggle(Icons.Outlined.LocalCafe, stringResource(R.string.amenity_cafeteria), cafeteria, onCafeteria)
        }
    }
}

@Composable
private fun AmenityToggle(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = CpSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CpSpacing.md),
    ) {
        Icon(icon, null, tint = if (checked) CpColors.Primary else CpColors.OnSurfaceVariant, modifier = Modifier.size(22.dp))
        Text(label, style = CpTheme.type.labelLg, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
        CpSwitch(checked, onChange)
    }
}

// ───────────────────────────── 15. Owner-application status ─────────────────────────────

@HiltViewModel
class ApplicationStatusViewModel @Inject constructor(apps: ApplicationRepository) : CpViewModel() {
    private val loaded = MutableStateFlow(false)
    val ui: StateFlow<Load<OwnerApplication?>> = combine(apps.observeMine(), loaded) { a, _ -> Load.Ready(a) as Load<OwnerApplication?> }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)
}

@Composable
fun ApplicationStatusScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenOwner: () -> Unit,
    vm: ApplicationStatusViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.app_status_title), onBack)
            val load = ui
            if (load !is Load.Ready) {
                LoadingState()
                return@Column
            }
            val a = load.value
            if (a == null) {
                EmptyState(Icons.Outlined.Stadium, stringResource(R.string.app_none_title), stringResource(R.string.app_none_body)) {
                    CpButton(stringResource(R.string.profile_cta_button), onEdit, size = BtnSize.Sm)
                }
                return@Column
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val (icon, color, title) = when (a.status) {
                    ApplicationStatus.PENDING -> Triple(Icons.Outlined.HourglassTop, CpColors.Warning, stringResource(R.string.app_pending_title))
                    ApplicationStatus.REJECTED -> Triple(Icons.Outlined.HighlightOff, CpColors.Error, stringResource(R.string.app_rejected_title))
                    ApplicationStatus.APPROVED -> Triple(Icons.Outlined.CheckCircle, CpColors.Primary, stringResource(R.string.app_approved_title))
                }
                IconTile(icon, color, size = 88.dp, iconSize = 48.dp, border = color.copy(alpha = 0.4f))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                    Text(title, style = CpTheme.type.headlineLgMobile, color = CpColors.OnSurface, textAlign = TextAlign.Center)
                    when (a.status) {
                        ApplicationStatus.PENDING -> Text(stringResource(R.string.app_pending_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                        ApplicationStatus.APPROVED -> Text(stringResource(R.string.app_approved_body), style = CpTheme.type.bodyMd, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                        ApplicationStatus.REJECTED -> Unit
                    }
                    CpBadge(a.requestNumber, ltr = true, style = CpTheme.type.monoSm, content = color, border = color.copy(alpha = 0.4f))
                }
                if (a.status == ApplicationStatus.REJECTED) {
                    Column(
                        Modifier.fillMaxWidth().clip(CpShapes.md).background(CpColors.Error.copy(alpha = 0.08f))
                            .border(1.dp, CpColors.Error.copy(alpha = 0.4f), CpShapes.md).padding(CpSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CpSpacing.xs),
                    ) {
                        Text(stringResource(R.string.app_rejected_reason), style = CpTheme.type.labelLg, color = CpColors.Error)
                        Text(a.rejectReason ?: "–", style = CpTheme.type.bodyMd, color = CpColors.OnSurface)
                    }
                }
                CpCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                        CourtImage(a.photos.firstOrNull(), null, Modifier.size(56.dp).clip(CpShapes.md))
                        Column(Modifier.weight(1f)) {
                            Text(a.courtName, style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                            Text(a.address, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, maxLines = 2)
                        }
                    }
                    HDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        InfoCell(stringResource(R.string.app_submitted_at), TimeUtils.dateTime(a.createdAt, lang), Modifier.weight(1f))
                        InfoCell(stringResource(R.string.apply_price), priceLabel(a.pricePerHour), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                        InfoCell(stringResource(R.string.apply_surface), surfaceLabel(a.surface), Modifier.weight(1f))
                        InfoCell(stringResource(R.string.apply_phone), a.phone, Modifier.weight(1f), valueStyle = CpTheme.type.monoSm)
                    }
                }
                if (a.status == ApplicationStatus.PENDING && BuildConfig.DEBUG) {
                    Text(stringResource(R.string.app_dev_hint), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            when (a.status) {
                ApplicationStatus.REJECTED -> BottomBar {
                    CpButton(stringResource(R.string.app_edit_resubmit), onEdit, Modifier.weight(1f), icon = Icons.Outlined.Edit)
                }
                ApplicationStatus.APPROVED -> BottomBar {
                    CpButton(stringResource(R.string.app_open_owner), onOpenOwner, Modifier.weight(1f), icon = Icons.Outlined.Stadium)
                }
                ApplicationStatus.PENDING -> Unit
            }
        }
    }
}

@Suppress("unused")
private val unusedColor = Color.Unspecified
