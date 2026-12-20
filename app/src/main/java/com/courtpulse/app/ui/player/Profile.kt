package com.courtpulse.app.ui.player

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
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
import com.courtpulse.app.R
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.LAST_CLOSE_HOUR
import com.courtpulse.app.domain.NewCourtForm
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.User
import com.courtpulse.app.domain.hourText
import com.courtpulse.app.domain.isGoogleMapsLink
import com.courtpulse.app.domain.maxCloseHour
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.areaLabel
import com.courtpulse.app.ui.components.BottomBar
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpChip
import com.courtpulse.app.ui.components.CpIconButton
import com.courtpulse.app.ui.components.CpTextField
import com.courtpulse.app.ui.components.FullScreenBox
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

// ───────────────────────────── 12. Profile (player and owner) ─────────────────────────────

@HiltViewModel
class ProfileViewModel @Inject constructor(auth: AuthRepository) : CpViewModel() {
    val user: StateFlow<User?> = auth.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ProfileScreen(
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit,
    onOwnerArea: () -> Unit,
    onTerms: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    CollectMessages(vm)
    val user by vm.user.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(CpColors.Surface).verticalScroll(rememberScrollState())) {
        TabHeader(stringResource(R.string.tab_profile))
        Column(
            Modifier.padding(start = CpSpacing.page, end = CpSpacing.page, bottom = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            // Header card: initial + name + phone + role (read-only: the backend has no profile-edit route)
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
                        user?.phone?.let { LtrText(it, CpTheme.type.monoSm, CpColors.OnSurfaceVariant) }
                        CpBadge(
                            stringResource(if (user?.isOwner == true) R.string.profile_badge_owner else R.string.profile_badge_player),
                            style = CpTheme.type.labelSm,
                        )
                    }
                }
            }

            // Owners get a shortcut to their courts. Players have nothing here: the role is fixed at sign-up.
            if (user?.isOwner == true) OwnerCta(onOwnerArea)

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
            }
            CpButton(
                stringResource(R.string.action_logout), onLogout, Modifier.fillMaxWidth(), style = BtnStyle.OutlineDanger,
                icon = Icons.AutoMirrored.Outlined.Logout,
            )
        }
    }
}

@Composable
private fun OwnerCta(onOwner: () -> Unit) {
    CpCard(border = CpColors.Primary.copy(alpha = 0.4f), onClick = onOwner) {
        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Outlined.Stadium, CpColors.Primary, size = 48.dp, iconSize = 26.dp, shape = CpShapes.md)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(stringResource(R.string.profile_owner_title), style = CpTheme.type.titleMd, color = CpColors.OnSurface)
                Text(stringResource(R.string.profile_owner_body), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
        }
        CpButton(stringResource(R.string.profile_owner_button), onOwner, style = BtnStyle.Primary, size = BtnSize.Sm)
    }
}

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

// ───────────────────────────── 13. Add-court form (owners) ─────────────────────────────

/**
 * Only what the backend takes: name, address, maps link, area, price per hour, one opening range and 3-5 photos.
 * The court's phone is the owner's login number, so it is not asked here.
 */
data class AddCourtForm(
    val courtName: String = "",
    val address: String = "",
    val mapsLink: String = "",
    val areaId: Long? = null,
    /** EGP per hour: converted to piasters by the repository. */
    val price: String = "250",
    val openHour: Int = 16,
    val closeHour: Int = LAST_CLOSE_HOUR,
    /** Local image Uris (as text); uploaded one by one after the court is created. */
    val photos: List<String> = emptyList(),
    val showErrors: Boolean = false,
) {
    val priceInt: Int? get() = price.toIntOrNull()?.takeIf { it > 0 }
    val nameError get() = courtName.isBlank()
    val addressError get() = address.isBlank()
    val mapsError get() = !isGoogleMapsLink(mapsLink)
    val areaError get() = areaId == null
    val priceError get() = priceInt == null
    val photosError get() = photos.size !in MIN_PHOTOS..MAX_PHOTOS
    val valid get() = !nameError && !addressError && !mapsError && !areaError && !priceError && !photosError
}

const val MIN_PHOTOS = 3
const val MAX_PHOTOS = 5

/** The court is live as soon as it is added. A player account can't reach this screen (one role per account). */
@HiltViewModel
class AddCourtViewModel @Inject constructor(private val owner: OwnerRepository) : CpViewModel() {
    private val _form = MutableStateFlow(AddCourtForm())
    val form: StateFlow<AddCourtForm> = _form.asStateFlow()
    private val _added = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    /** Emits the new court id. */
    val added: SharedFlow<Long> = _added.asSharedFlow()

    fun update(f: (AddCourtForm) -> AddCourtForm) = _form.update(f)

    /** Changing the opening hour keeps the closing hour valid (after opening, at most 23:00). */
    fun setOpen(h: Int) = _form.update { it.copy(openHour = h, closeHour = it.closeHour.coerceIn(h + 1, maxCloseHour(h))) }
    fun setClose(h: Int) = _form.update { it.copy(closeHour = h.coerceIn(it.openHour + 1, maxCloseHour(it.openHour))) }

    fun addPhotos(uris: List<String>) = _form.update { it.copy(photos = (it.photos + uris).distinct().take(MAX_PHOTOS)) }
    fun removePhoto(p: String) = _form.update { it.copy(photos = it.photos - p) }

    fun submit() {
        val f = _form.value
        if (!f.valid) {
            _form.update { it.copy(showErrors = true) }
            toast(if (f.photosError) R.string.apply_err_photos else R.string.err_validation)
            return
        }
        // Creating the court twice is never retried: the repository creates it once, then uploads the photos.
        action("submit") {
            val result = owner.addCourt(
                NewCourtForm(
                    courtName = f.courtName.trim(),
                    address = f.address.trim(),
                    mapsLink = f.mapsLink.trim(),
                    areaId = f.areaId!!,
                    pricePerHour = f.priceInt!!,
                    openHour = f.openHour,
                    closeHour = f.closeHour,
                    photos = f.photos,
                ),
            )
            // The court exists even if some photos failed: the owner adds the missing ones from "edit court".
            if (result.failedPhotos > 0) toast(R.string.apply_photos_partial, result.failedPhotos) else toast(R.string.apply_submitted)
            _added.emit(result.court.id)
        }
    }
}

@Composable
fun AddCourtScreen(onBack: () -> Unit, onAdded: (Long) -> Unit, vm: AddCourtViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val f by vm.form.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.added.collect { onAdded(it) } }

    FullScreenBox {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.apply_title), onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(CpSpacing.page),
                verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
            ) {
                PhotosEditor(f.photos, f.showErrors && f.photosError, vm::addPhotos, vm::removePhoto)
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
                AreaPicker(f.areaId, f.showErrors && f.areaError) { id -> vm.update { it.copy(areaId = id) } }
                CpTextField(
                    f.price, { v -> vm.update { it.copy(price = v.filter(Char::isDigit).take(5)) } }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.apply_price), ltr = true, mono = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = f.showErrors && f.priceError,
                )
                if (f.showErrors && f.priceError) FieldError(stringResource(R.string.apply_price_error))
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
            }
            BottomBar {
                CpButton(stringResource(R.string.apply_submit), vm::submit, Modifier.weight(1f), loading = busy == "submit")
            }
        }
    }
}

/** Area by id (the backend takes area_id): chips grouped by city. */
@Composable
fun AreaPicker(selectedId: Long?, error: Boolean, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
        Text(
            stringResource(R.string.filter_area), style = CpTheme.type.labelMd,
            color = if (error) CpColors.Error else CpColors.OnSurfaceVariant,
        )
        Area.all.groupBy { it.city }.forEach { (city, areas) ->
            Text(city, style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm), verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                areas.forEach { a -> CpChip(areaLabel(a), a.id == selectedId, { onSelect(a.id) }) }
            }
        }
    }
}

/**
 * Dashed "ارفع 3 إلى 5 صور" box + thumbnails, using the system photo picker.
 * [photos] are local Uris (add form) or server URLs (edit screen, first one = cover).
 * Compression to under 4 MB happens when the photo is uploaded, not here.
 */
@Composable
fun PhotosEditor(
    photos: List<String>,
    error: Boolean,
    onAdd: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    /** Edit screen only: the first photo is the cover, the others get a "set as cover" button. */
    onSetCover: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val remaining = (MAX_PHOTOS - photos.size).coerceAtLeast(0)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)) { uris: List<Uri> ->
        uris.forEach { u ->
            runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        onAdd(uris.take(remaining).map { it.toString() })
    }
    Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.apply_photos), style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant)
            LtrText(
                "${photos.size}/$MAX_PHOTOS", CpTheme.type.monoSm,
                if (photos.size in MIN_PHOTOS..MAX_PHOTOS) CpColors.Primary else CpColors.OnSurfaceVariant,
            )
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
                photos.forEachIndexed { i, p ->
                    Box(Modifier.size(88.dp)) {
                        CourtImage(p, null, Modifier.size(88.dp).clip(CpShapes.md))
                        CpIconButton(
                            Icons.Outlined.Close, stringResource(R.string.cd_remove_photo), { onRemove(p) },
                            Modifier.align(Alignment.TopEnd).padding(4.dp), size = 26.dp, iconSize = 16.dp,
                            container = CpColors.Surface.copy(alpha = 0.85f),
                        )
                        if (onSetCover != null) {
                            if (i == 0) {
                                Text(
                                    stringResource(R.string.photo_cover), style = CpTheme.type.labelSm, color = CpColors.OnPrimary,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(CpShapes.sm)
                                        .background(CpColors.Primary).padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            } else {
                                CpIconButton(
                                    Icons.Outlined.Star, stringResource(R.string.cd_set_cover), { onSetCover(p) },
                                    Modifier.align(Alignment.BottomStart).padding(4.dp), size = 26.dp, iconSize = 16.dp,
                                    container = CpColors.Surface.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FieldError(text: String) {
    Text(text, style = CpTheme.type.bodySm, color = CpColors.Error, modifier = Modifier.padding(horizontal = CpSpacing.xs))
}

/** Read-only field that opens a list of hours (00:00 - 23:00: the backend closes the day at 23:00). */
@Composable
fun HourDropdown(label: String, hour: Int, options: List<Int>, modifier: Modifier, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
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
                LtrText(hourText(hour), CpTheme.type.labelLg, CpColors.OnSurface, Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, null, tint = CpColors.OnSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            DropdownMenu(expanded, { expanded = false }, Modifier.heightIn(max = 320.dp)) {
                options.forEach { h ->
                    DropdownMenuItem(
                        text = { LtrText(hourText(h), CpTheme.type.labelLg, if (h == hour) CpColors.Primary else CpColors.OnSurface) },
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
