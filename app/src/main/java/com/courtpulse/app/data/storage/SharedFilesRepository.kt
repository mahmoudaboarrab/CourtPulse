package com.courtpulse.app.data.storage

import android.content.Context
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.core.withLanguage
import com.courtpulse.app.di.AppScope
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.CheckReport
import com.courtpulse.app.domain.CorruptReason
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.DecodeResult
import com.courtpulse.app.domain.FileEvent
import com.courtpulse.app.domain.FileHints
import com.courtpulse.app.domain.FileStateChecker
import com.courtpulse.app.domain.FileStatus
import com.courtpulse.app.domain.HintInput
import com.courtpulse.app.domain.ImportPlan
import com.courtpulse.app.domain.SettingsRepository
import com.courtpulse.app.domain.SharedKind
import com.courtpulse.app.domain.TrackedFile
import com.courtpulse.app.domain.UserDataCodec
import com.courtpulse.app.domain.UserDataFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class SaveResult { SAVED, ALREADY_SAVED, NOTHING_TO_SAVE, NEEDS_PERMISSION, NOT_SIGNED_IN, FAILED }

data class SaveOutcome(val result: SaveResult, val count: Int = 0)

/** What the files screen shows. */
data class SharedFilesState(
    val images: List<TrackedFile> = emptyList(),
    /** uri -> status found by the last check. */
    val imageStatus: Map<String, FileStatus> = emptyMap(),
    val data: TrackedFile? = null,
    val dataStatus: FileStatus? = null,
    /** Not null = the data file was edited into something the app can't use (sync is paused). */
    val corrupt: CorruptReason? = null,
    val events: List<FileEvent> = emptyList(),
    val imagesDeleted: Int = 0,
    val lastImport: ImportPlan? = null,
    val hintProgress: Int = 0,
    /** false until the first check finished. */
    val checked: Boolean = false,
) {
    val hint: HintInput get() = HintInput(images.size, data != null, hintProgress)
}

/**
 * The app's own record of its shared files. Lives ONLY in internal storage (filesDir), never in shared storage:
 * "Clear data" wipes it, and the next check rebuilds it from the files still in Download / Documents.
 */
@Serializable
private data class SharedIndex(
    val images: List<TrackedFile> = emptyList(),
    val data: TrackedFile? = null,
    val hintProgress: Int = 0,
    /** The settings last written to / read from the data file (to know when it must be rewritten). */
    val lastModel: UserDataFile? = null,
)

/**
 * Coordinates receipt images + the editable data file:
 *  - checks them on app start / resume / "check now" (deleted, renamed, edited, half-saved),
 *  - imports SAFE edits of the data file (language + favourites only),
 *  - keeps the data file in sync with the app (never overwriting an edit that was not imported yet).
 * Every public call catches everything: a file touched by hand can never crash the app.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Singleton
class SharedFilesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: SharedStorage,
    private val auth: AuthRepository,
    private val courts: CourtRepository,
    private val bookings: BookingRepository,
    private val settings: SettingsRepository,
    private val clock: AppClock,
    @AppScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SharedFilesState())
    val state: StateFlow<SharedFilesState> = _state.asStateFlow()

    private val indexFile get() = File(context.filesDir, INDEX_FILE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    init {
        val userId = auth.currentUser.map { it?.id }.distinctUntilChanged()
        // A new sign-in: favourites saved in the file can be imported now.
        scope.launch { userId.catch { }.collect { refresh() } }
        // Auto-sync: the app changed language / favourites -> rewrite the data file (if the user created one).
        scope.launch {
            userId.flatMapLatest { id ->
                if (id == null) emptyFlow()
                else combine(settings.settings.map { it.language }, courts.observeFavoriteIds()) { l, f -> l to f }
            }
                .distinctUntilChanged()
                .debounce(SYNC_DEBOUNCE_MS)
                .catch { }
                .collect { runCatching { sync() } }
        }
    }

    fun needsPermission(kind: SharedKind): Boolean = runCatching { storage.needsPermission(kind) }.getOrDefault(false)

    fun refreshInBackground() {
        scope.launch { refresh() }
    }

    suspend fun refresh(): SharedFilesState = mutex.withLock { safeCheck() }

    suspend fun nextHint() = mutex.withLock {
        runCatching {
            val progress = FileHints.next(_state.value.hint)
            saveIndex((loadIndex() ?: SharedIndex()).copy(hintProgress = progress))
            _state.value = _state.value.copy(hintProgress = progress)
        }
    }

    fun dismissEvents() {
        _state.value = _state.value.copy(events = emptyList(), lastImport = null, imagesDeleted = 0)
    }

    /** One booking receipt as a PNG in Download/CourtPulse. */
    suspend fun saveReceipt(booking: Booking): SaveOutcome = mutex.withLock {
        runCatching { saveReceiptLocked(booking) }.getOrDefault(SaveOutcome(SaveResult.FAILED))
    }

    /** Receipts of the upcoming bookings (max [MAX_RECEIPTS_AT_ONCE]); already saved ones are skipped. */
    suspend fun saveUpcomingReceipts(): SaveOutcome = mutex.withLock {
        runCatching {
            if (auth.currentUserOnce() == null) return@runCatching SaveOutcome(SaveResult.NOT_SIGNED_IN)
            if (storage.needsPermission(SharedKind.RECEIPT_IMAGE)) return@runCatching SaveOutcome(SaveResult.NEEDS_PERMISSION)
            val now = clock.now()
            val upcoming = bookings.observeMyBookings().first().filter { it.isUpcoming(now) }.sortedBy { it.startAt }
            if (upcoming.isEmpty()) return@runCatching SaveOutcome(SaveResult.NOTHING_TO_SAVE)
            var saved = 0
            var failed = false
            upcoming.take(MAX_RECEIPTS_AT_ONCE).forEach { b ->
                when (saveReceiptLocked(b).result) {
                    SaveResult.SAVED -> saved++
                    SaveResult.FAILED -> failed = true
                    else -> Unit
                }
            }
            when {
                saved > 0 -> SaveOutcome(SaveResult.SAVED, saved)
                failed -> SaveOutcome(SaveResult.FAILED)
                else -> SaveOutcome(SaveResult.ALREADY_SAVED)
            }
        }.getOrDefault(SaveOutcome(SaveResult.FAILED))
    }

    /** Creates the data file, or rebuilds it from the app (after a bad edit / deletion). */
    suspend fun saveDataFile(): SaveOutcome = mutex.withLock {
        runCatching {
            if (auth.currentUserOnce() == null) return@runCatching SaveOutcome(SaveResult.NOT_SIGNED_IN)
            if (storage.needsPermission(SharedKind.DATA_FILE)) return@runCatching SaveOutcome(SaveResult.NEEDS_PERMISSION)
            if (writeDataLocked(force = true)) {
                _state.value = _state.value.copy(
                    corrupt = null, dataStatus = FileStatus.OK,
                    events = _state.value.events - setOf(FileEvent.DATA_CORRUPT, FileEvent.DATA_DELETED, FileEvent.READ_FAILED),
                )
                SaveOutcome(SaveResult.SAVED)
            } else {
                SaveOutcome(SaveResult.FAILED)
            }
        }.getOrDefault(SaveOutcome(SaveResult.FAILED))
    }

    /** After a reinstall: the user picked the old data file in the system picker -> link it and import it. */
    suspend fun adopt(uri: String): SaveOutcome = mutex.withLock {
        runCatching {
            val picked = storage.adoptPicked(uri) ?: return@runCatching SaveOutcome(SaveResult.FAILED)
            // sha256 = null -> the next check reads it as "never read" and imports it.
            saveIndex((loadIndex() ?: SharedIndex()).copy(data = picked, lastModel = null))
            val st = checkLocked()
            if (st.corrupt != null || st.data == null) SaveOutcome(SaveResult.FAILED) else SaveOutcome(SaveResult.SAVED)
        }.getOrDefault(SaveOutcome(SaveResult.FAILED))
    }

    // ───────────────────────── internals (called with the mutex held) ─────────────────────────

    private suspend fun sync() = mutex.withLock {
        // Check first: an edit made by hand is imported before anything is written, never overwritten.
        val st = safeCheck()
        if (st.data != null && st.corrupt == null) runCatching { writeDataLocked(force = false) }
    }

    private suspend fun safeCheck(): SharedFilesState =
        runCatching { checkLocked() }.getOrElse { _state.value.copy(checked = true) }

    private suspend fun checkLocked(): SharedFilesState {
        val prev = _state.value
        val cleaned = storage.deletePendingLeftovers()
        // No index = first run or "Clear data": rebuild it from the app's files still in shared storage.
        val idx = loadIndex() ?: SharedIndex(
            images = storage.findOwn(SharedKind.RECEIPT_IMAGE),
            data = storage.findOwn(SharedKind.DATA_FILE).firstOrNull(),
        )

        // Images: deleted -> forgotten; renamed / changed -> remembered as they are now.
        var deleted = 0
        var edited = 0
        val statuses = mutableMapOf<String, FileStatus>()
        val images = idx.images.mapNotNull { t ->
            val m = storage.meta(t.uri)
            when (val s = FileStateChecker.status(t, m)) {
                FileStatus.MISSING -> { deleted++; null }
                FileStatus.OK, FileStatus.PENDING -> t.also { statuses[it.uri] = s }
                FileStatus.RENAMED, FileStatus.MODIFIED -> {
                    edited++
                    statuses[t.uri] = s
                    t.copy(name = m!!.name, size = m.size, modifiedMs = m.modifiedMs, bookingCode = t.bookingCode ?: SharedPaths.codeOf(m.name))
                }
            }
        }

        // Data file.
        var data = idx.data
        var lastModel = idx.lastModel
        var dataStatus: FileStatus? = null
        var corrupt: CorruptReason? = null
        var readFailed = false
        var imported: ImportPlan? = null
        val tracked = data
        if (tracked != null) {
            val m = storage.meta(tracked.uri)
            if (m == null) {
                dataStatus = FileStatus.MISSING
                data = null
                lastModel = null
            } else if (m.pending) {
                dataStatus = FileStatus.PENDING
            } else {
                when (val r = storage.readText(tracked.uri, UserDataCodec.MAX_BYTES)) {
                    ReadResult.Missing -> {
                        dataStatus = FileStatus.MISSING
                        data = null
                        lastModel = null
                    }
                    ReadResult.TooBig -> {
                        dataStatus = FileStatus.MODIFIED
                        corrupt = CorruptReason.TOO_BIG
                    }
                    ReadResult.Unreadable -> {
                        dataStatus = FileStateChecker.status(tracked, m)
                        readFailed = true
                    }
                    is ReadResult.Text -> {
                        dataStatus = FileStateChecker.status(tracked, m, r.sha256)
                        val changed = tracked.sha256 == null || tracked.sha256 != r.sha256
                        if (!changed) {
                            // Same content (maybe renamed): just remember the new name / date.
                            data = tracked.copy(name = m.name, size = m.size, modifiedMs = m.modifiedMs)
                        } else {
                            when (val d = UserDataCodec.decode(r.text)) {
                                // Keep the OLD hash: the file stays "changed" and sync stays paused until it's fixed.
                                is DecodeResult.Corrupt -> corrupt = d.reason
                                is DecodeResult.Ok -> {
                                    val (plan, complete) = applyImport(d.data)
                                    if (!plan.isEmpty) imported = plan
                                    // Not signed in: favourites can't be applied yet -> read it again after sign-in.
                                    if (complete) {
                                        data = tracked.copy(name = m.name, size = m.size, modifiedMs = m.modifiedMs, sha256 = r.sha256)
                                        lastModel = d.data
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val found = FileHints.events(
            CheckReport(dataStatus, corrupt != null, readFailed, imported != null, deleted, edited, cleaned),
        )
        // Info events stay until dismissed; error events only while the problem is still there.
        val sticky = prev.events.filter { it != FileEvent.DATA_CORRUPT && it != FileEvent.READ_FAILED }
        val events = (sticky + found).distinct().sortedBy { it.ordinal }

        saveIndex(SharedIndex(images, data, idx.hintProgress, lastModel))
        val st = SharedFilesState(
            images = images,
            imageStatus = statuses,
            data = data,
            dataStatus = dataStatus,
            corrupt = corrupt,
            events = events,
            imagesDeleted = if (deleted > 0) deleted + prev.imagesDeleted else prev.imagesDeleted,
            lastImport = imported ?: prev.lastImport?.takeIf { FileEvent.DATA_IMPORTED in events },
            hintProgress = idx.hintProgress,
            checked = true,
        )
        _state.value = st
        return st
    }

    /** Applies the SAFE fields of an edited file. second = false when favourites had to wait for a sign-in. */
    private suspend fun applyImport(file: UserDataFile): Pair<ImportPlan, Boolean> {
        val user = auth.currentUserOnce()
        val language = settings.settings.first().language
        val favorites = if (user != null) courts.observeFavoriteIds().first() else emptySet()
        val known = courts.observeCourts().first().map { it.id }.toSet()
        val full = UserDataCodec.plan(file, language, favorites, known)
        val plan = if (user == null) full.copy(add = emptySet(), remove = emptySet(), ignoredIds = emptySet()) else full
        // Language is a device setting (works signed out). Changing it recreates the activity.
        plan.language?.let { runCatching { settings.setLanguage(it) } }
        (plan.add + plan.remove).forEach { id -> runCatching { courts.toggleFavorite(id) } }
        return plan to (user != null)
    }

    /** Writes the app's current settings to the data file. force = create / rebuild even if nothing changed. */
    private suspend fun writeDataLocked(force: Boolean): Boolean {
        auth.currentUserOnce() ?: return false
        val idx = loadIndex() ?: SharedIndex()
        val language = settings.settings.first().language
        val model = UserDataCodec.snapshot(language, courts.observeFavoriteIds().first(), localized(language).getString(R.string.files_data_help))
        if (!force && (idx.data == null || model.sameSettings(idx.lastModel))) return true
        val text = UserDataCodec.encode(model)
        // A linked file we can only read (picked after a reinstall) -> create a fresh one instead.
        val written = storage.writeData(idx.data, text) ?: storage.writeData(null, text) ?: return false
        saveIndex(idx.copy(data = written, lastModel = model))
        _state.value = _state.value.copy(data = written, dataStatus = FileStatus.OK)
        return true
    }

    private suspend fun saveReceiptLocked(booking: Booking): SaveOutcome {
        if (storage.needsPermission(SharedKind.RECEIPT_IMAGE)) return SaveOutcome(SaveResult.NEEDS_PERMISSION)
        val idx = loadIndex() ?: SharedIndex()
        val existing = idx.images.firstOrNull { it.bookingCode == booking.code }
        if (existing != null && storage.meta(existing.uri) != null) return SaveOutcome(SaveResult.ALREADY_SAVED)
        val language = settings.settings.first().language
        val png = ReceiptRenderer.renderPng(receiptOf(booking, language)) ?: return SaveOutcome(SaveResult.FAILED)
        val saved = storage.saveImage(SharedPaths.receiptName(booking.code), png, booking.code) ?: return SaveOutcome(SaveResult.FAILED)
        val images = idx.images.filterNot { it.bookingCode == booking.code } + saved
        saveIndex(idx.copy(images = images))
        _state.value = _state.value.copy(
            images = images,
            imageStatus = _state.value.imageStatus + (saved.uri to FileStatus.OK),
        )
        return SaveOutcome(SaveResult.SAVED, 1)
    }

    private fun receiptOf(b: Booking, lang: AppLanguage): ReceiptRenderer.Receipt {
        val c = localized(lang)
        return ReceiptRenderer.Receipt(
            title = c.getString(R.string.receipt_title),
            codeLabel = c.getString(R.string.success_code_label),
            code = b.code,
            rows = listOf(
                c.getString(R.string.receipt_court) to b.court.displayName(lang),
                c.getString(R.string.label_day) to TimeUtils.fullDay(b.date, lang),
                c.getString(R.string.label_time) to b.timeRange,
                c.getString(R.string.label_price) to c.getString(R.string.price_egp, b.price),
                c.getString(R.string.label_payment) to c.getString(R.string.payment_cash),
            ),
            footer = c.getString(R.string.receipt_footer),
            rtl = lang == AppLanguage.AR,
        )
    }

    private fun localized(lang: AppLanguage): Context = runCatching { context.withLanguage(lang) }.getOrDefault(context)

    // ───────────────────────── internal index (filesDir only) ─────────────────────────

    /** null = no index (first run / after "Clear data") or unreadable -> rebuilt by the next check. */
    private suspend fun loadIndex(): SharedIndex? = withContext(Dispatchers.IO) {
        runCatching {
            val f = indexFile
            if (!f.isFile) null else json.decodeFromString(SharedIndex.serializer(), f.readText())
        }.getOrNull()
    }

    private suspend fun saveIndex(index: SharedIndex) = withContext(Dispatchers.IO) {
        runCatching {
            val f = indexFile
            val tmp = File(f.parentFile, "$INDEX_FILE.tmp")
            tmp.writeText(json.encodeToString(SharedIndex.serializer(), index))
            if (!tmp.renameTo(f)) {
                f.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        private const val INDEX_FILE = "shared_files_index.json"
        const val SYNC_DEBOUNCE_MS = 1_500L
        const val MAX_RECEIPTS_AT_ONCE = 10
    }
}
