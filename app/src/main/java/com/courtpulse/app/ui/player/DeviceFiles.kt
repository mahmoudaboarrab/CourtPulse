package com.courtpulse.app.ui.player

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.courtpulse.app.R
import com.courtpulse.app.data.storage.SaveOutcome
import com.courtpulse.app.data.storage.SaveResult
import com.courtpulse.app.data.storage.SharedFilesRepository
import com.courtpulse.app.data.storage.SharedStorage
import com.courtpulse.app.domain.FileEvent
import com.courtpulse.app.domain.FileHints
import com.courtpulse.app.domain.FileStatus
import com.courtpulse.app.domain.HintStep
import com.courtpulse.app.domain.SharedKind
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CpBadge
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.IconTile
import com.courtpulse.app.ui.components.LtrText
import com.courtpulse.app.ui.components.ScreenHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

// ───────────────────────────── "My files on this device" ─────────────────────────────
// Receipt images (Download/CourtPulse) + the editable settings file (Documents/CourtPulse), with step-by-step hints.

@HiltViewModel
class DeviceFilesViewModel @Inject constructor(private val files: SharedFilesRepository) : CpViewModel() {
    val state = files.state

    init {
        refresh()
    }

    fun needsPermission(kind: SharedKind) = files.needsPermission(kind)

    fun refresh() = action("check") { files.refresh() }

    fun nextHint() = action("hint") { files.nextHint() }

    fun dismiss() = files.dismissEvents()

    fun saveReceipts() = action("receipts") {
        val o = files.saveUpcomingReceipts()
        toast(o.messageRes(R.string.files_result_saved), o.count)
    }

    fun saveData() = action("data") {
        val o = files.saveDataFile()
        toast(o.messageRes(R.string.files_result_data_saved), o.count)
    }

    /** The file picked in the system picker (re-link after a reinstall). null = the user cancelled. */
    fun adopt(uri: Uri?) {
        if (uri == null) return
        action("adopt") {
            val ok = files.adopt(uri.toString()).result == SaveResult.SAVED
            toast(if (ok) R.string.files_result_linked else R.string.files_result_link_failed)
        }
    }

    fun permissionDenied() = toast(R.string.files_result_permission)
}

/** Message for a save result (extra format args are ignored by strings without placeholders). */
@StringRes
internal fun SaveOutcome.messageRes(@StringRes saved: Int): Int = when (result) {
    SaveResult.SAVED -> saved
    SaveResult.ALREADY_SAVED -> R.string.files_result_already
    SaveResult.NOTHING_TO_SAVE -> R.string.files_result_nothing
    SaveResult.NEEDS_PERMISSION -> R.string.files_result_permission
    SaveResult.NOT_SIGNED_IN -> R.string.files_result_signin
    SaveResult.FAILED -> R.string.files_result_failed
}

@Composable
fun DeviceFilesScreen(onBack: () -> Unit, vm: DeviceFilesViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val st by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    // Android 8-10 only: the old storage permission, asked right before the save that needs it.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val run = pending
        pending = null
        if (granted) run?.invoke() else vm.permissionDenied()
    }
    val withPermission: (SharedKind, () -> Unit) -> Unit = { kind, run ->
        if (vm.needsPermission(kind)) {
            pending = run
            permission.launch(SharedStorage.LEGACY_PERMISSION)
        } else {
            run()
        }
    }
    // After a reinstall the app can't see its old file any more: the user points at it once.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.adopt(it) }

    Column(Modifier.fillMaxSize().background(CpColors.Surface)) {
        ScreenHeader(stringResource(R.string.files_title), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = CpSpacing.page, end = CpSpacing.page, bottom = CpSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
        ) {
            Text(stringResource(R.string.files_intro), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)

            // Progressive hint: images -> "the data file is not here" -> where it is -> how to edit / delete.
            val hint = st.hint
            CpCard(border = CpColors.Primary.copy(alpha = 0.4f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Outlined.Lightbulb, CpColors.Primary, size = 40.dp, iconSize = 22.dp, shape = CpShapes.md)
                    Text(
                        stringResource(R.string.files_hint_counter, FileHints.position(hint), FileHints.steps(hint).size),
                        style = CpTheme.type.labelMd, color = CpColors.OnSurfaceVariant,
                    )
                }
                Text(stringResource(FileHints.current(hint).textRes()), style = CpTheme.type.bodyMd, color = CpColors.OnSurface)
                if (FileHints.hasNext(hint)) {
                    CpButton(stringResource(R.string.files_hint_next), vm::nextHint, style = BtnStyle.Secondary, size = BtnSize.Sm)
                }
            }

            // What the last check found (deleted / edited / corrupt / imported ...).
            if (st.events.isNotEmpty()) {
                CpCard(border = CpColors.Warning.copy(alpha = 0.4f)) {
                    st.events.forEach { e ->
                        Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = CpColors.Warning, modifier = Modifier.size(18.dp))
                            Text(stringResource(e.textRes(), st.imagesDeleted), style = CpTheme.type.bodySm, color = CpColors.OnSurface, modifier = Modifier.weight(1f))
                        }
                        if (e == FileEvent.DATA_IMPORTED) {
                            st.lastImport?.let { p ->
                                if (p.language != null) {
                                    Text(stringResource(R.string.files_import_language), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                                }
                                Text(
                                    stringResource(R.string.files_import_details, p.add.size, p.remove.size, p.ignoredIds.size),
                                    style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                        if (FileEvent.DATA_CORRUPT in st.events || FileEvent.DATA_DELETED in st.events) {
                            CpButton(
                                stringResource(R.string.files_rebuild_data), { withPermission(SharedKind.DATA_FILE, vm::saveData) },
                                Modifier.weight(1f), style = BtnStyle.Primary, size = BtnSize.Sm, enabled = busy == null,
                            )
                        }
                        CpButton(stringResource(R.string.files_dismiss), vm::dismiss, Modifier.weight(1f), style = BtnStyle.Secondary, size = BtnSize.Sm)
                    }
                }
            }

            // Receipt images (Download/CourtPulse).
            Text(stringResource(R.string.files_section_images), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
            CpCard {
                if (st.images.isEmpty()) {
                    Text(stringResource(R.string.files_images_empty), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                } else {
                    st.images.take(MAX_LISTED).forEachIndexed { i, f ->
                        if (i > 0) HDivider()
                        FileRow(Icons.Outlined.Image, f.name, f.folder, st.imageStatus[f.uri] ?: FileStatus.OK, corrupt = false)
                    }
                }
                CpButton(
                    stringResource(R.string.files_save_receipts), { withPermission(SharedKind.RECEIPT_IMAGE, vm::saveReceipts) },
                    Modifier.fillMaxWidth(), style = BtnStyle.Primary, size = BtnSize.Sm, icon = Icons.Outlined.Download, enabled = busy == null,
                )
            }

            // The settings file (Documents/CourtPulse), deliberately in another folder.
            Text(stringResource(R.string.files_section_data), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
            CpCard {
                val data = st.data
                if (data == null) {
                    Text(stringResource(R.string.files_data_empty), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
                } else {
                    FileRow(Icons.Outlined.Description, data.name, data.folder, st.dataStatus ?: FileStatus.OK, corrupt = st.corrupt != null)
                }
                CpButton(
                    stringResource(if (data == null) R.string.files_create_data else R.string.files_rebuild_data),
                    { withPermission(SharedKind.DATA_FILE, vm::saveData) },
                    Modifier.fillMaxWidth(), style = BtnStyle.Secondary, size = BtnSize.Sm, enabled = busy == null,
                )
                if (data == null || st.corrupt != null) {
                    CpButton(
                        stringResource(R.string.files_pick_old),
                        { runCatching { picker.launch(arrayOf("application/json", "text/*", "application/octet-stream")) } },
                        Modifier.fillMaxWidth(), style = BtnStyle.Secondary, size = BtnSize.Sm, icon = Icons.Outlined.FolderOpen, enabled = busy == null,
                    )
                }
            }

            CpButton(
                stringResource(R.string.files_check_now), vm::refresh, Modifier.fillMaxWidth(),
                style = BtnStyle.Secondary, icon = Icons.Outlined.Refresh, enabled = busy == null,
            )
        }
    }
}

@Composable
private fun FileRow(icon: ImageVector, name: String, folder: String, status: FileStatus, corrupt: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CpSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = CpColors.Primary, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
            LtrText(name, CpTheme.type.monoSm, CpColors.OnSurface)
            if (folder.isNotBlank()) {
                Text(stringResource(R.string.files_folder, folder), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant)
            }
        }
        val bad = corrupt || status != FileStatus.OK
        CpBadge(
            stringResource(if (corrupt) R.string.files_status_corrupt else status.labelRes()),
            content = if (bad) CpColors.Warning else CpColors.Primary,
        )
    }
}

private const val MAX_LISTED = 30

@StringRes
private fun HintStep.textRes(): Int = when (this) {
    HintStep.SAVE_FIRST -> R.string.files_hint_save_first
    HintStep.IMAGES_LOCATION -> R.string.files_hint_images_location
    HintStep.DATA_NOT_WITH_IMAGES -> R.string.files_hint_data_not_with_images
    HintStep.CREATE_DATA -> R.string.files_hint_create_data
    HintStep.DATA_LOCATION -> R.string.files_hint_data_location
    HintStep.HOW_TO_EDIT -> R.string.files_hint_how_to_edit
}

@StringRes
private fun FileEvent.textRes(): Int = when (this) {
    FileEvent.DATA_CORRUPT -> R.string.files_event_data_corrupt
    FileEvent.DATA_DELETED -> R.string.files_event_data_deleted
    FileEvent.READ_FAILED -> R.string.files_event_read_failed
    FileEvent.DATA_IMPORTED -> R.string.files_event_data_imported
    FileEvent.DATA_RENAMED -> R.string.files_event_data_renamed
    FileEvent.IMAGES_DELETED -> R.string.files_event_images_deleted
    FileEvent.IMAGES_EDITED -> R.string.files_event_images_edited
    FileEvent.SAVE_INTERRUPTED -> R.string.files_event_save_interrupted
}

@StringRes
private fun FileStatus.labelRes(): Int = when (this) {
    FileStatus.OK -> R.string.files_status_ok
    FileStatus.MISSING -> R.string.files_status_missing
    FileStatus.PENDING -> R.string.files_status_pending
    FileStatus.RENAMED -> R.string.files_status_renamed
    FileStatus.MODIFIED -> R.string.files_status_modified
}
