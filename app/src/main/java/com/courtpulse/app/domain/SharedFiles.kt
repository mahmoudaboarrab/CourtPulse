package com.courtpulse.app.domain

import kotlinx.serialization.Serializable

/*
 * Shared-storage files (pure part, unit-tested).
 *
 * Two kinds of data, never mixed:
 *  - BASE / static (seed courts, templates, icons, strings): stays inside the app (code, res/, Room, filesDir).
 *    It is never copied to shared storage.
 *  - USER files the person is meant to see, edit or delete by hand: only these go to shared storage
 *    (MediaStore), so they survive "Clear data" and uninstalling the app:
 *      - receipt images  -> Download/CourtPulse/CourtPulse_<code>.png
 *      - the data file   -> Documents/CourtPulse/courtpulse_data.json  (a different folder on purpose)
 * The Android side is data/storage/SharedStorage.kt; the app's own record of these files is internal only.
 */

@Serializable
enum class SharedKind { RECEIPT_IMAGE, DATA_FILE }

/** What the app last saw of one of its shared files (kept in internal storage only, never in shared storage). */
@Serializable
data class TrackedFile(
    val kind: SharedKind,
    /** content:// (MediaStore / picked document) or file:// (Android 9 and older). */
    val uri: String,
    val name: String,
    /** Folder shown to the user, e.g. "Download/CourtPulse". */
    val folder: String,
    val size: Long,
    val modifiedMs: Long,
    /** Content hash (data file only). null = never read yet (e.g. found again after "Clear data"). */
    val sha256: String? = null,
    /** Receipt images: the booking code they show (avoids saving the same receipt twice). */
    val bookingCode: String? = null,
)

/** What the system reports about a file right now. */
data class FileMeta(val name: String, val size: Long, val modifiedMs: Long, val pending: Boolean = false)

enum class FileStatus {
    OK,
    /** Deleted by hand (or not reachable any more). */
    MISSING,
    /** IS_PENDING = 1: a save that never finished (app killed while writing). */
    PENDING,
    RENAMED,
    /** Content (data file) or size / date (images) changed outside the app. */
    MODIFIED,
}

object FileStateChecker {
    /**
     * [meta] = what the system reports now (null = gone). [currentSha256] = hash of the content read now
     * (data file only). For the data file the content decides: re-saving without a change is still OK.
     */
    fun status(tracked: TrackedFile, meta: FileMeta?, currentSha256: String? = null): FileStatus = when {
        meta == null -> FileStatus.MISSING
        meta.pending -> FileStatus.PENDING
        currentSha256 != null && tracked.sha256 != null && currentSha256 != tracked.sha256 -> FileStatus.MODIFIED
        currentSha256 == null && (meta.size != tracked.size || meta.modifiedMs != tracked.modifiedMs) -> FileStatus.MODIFIED
        meta.name != tracked.name -> FileStatus.RENAMED
        else -> FileStatus.OK
    }
}
