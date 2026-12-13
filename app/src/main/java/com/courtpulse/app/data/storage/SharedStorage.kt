package com.courtpulse.app.data.storage

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.BaseColumns
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.courtpulse.app.domain.FileMeta
import com.courtpulse.app.domain.SharedKind
import com.courtpulse.app.domain.TrackedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Where the USER files go in shared storage. Base / static data (seed courts, templates, icons) never goes here.
 * The two kinds of user files are in different folders on purpose: people find the images in Download first
 * and then discover that the data file is somewhere else (Documents).
 */
object SharedPaths {
    /** Receipt images: the Downloads folder (where people look first). */
    const val IMAGES_FOLDER = "Download/CourtPulse"

    /** The editable data file: deliberately NOT next to the images. */
    const val DATA_FOLDER = "Documents/CourtPulse"
    const val DATA_FILE_NAME = "courtpulse_data.json"
    const val DATA_MIME = "application/json"
    const val IMAGE_MIME = "image/png"
    private const val RECEIPT_PREFIX = "CourtPulse_"

    fun receiptName(code: String) = "$RECEIPT_PREFIX$code.png"

    /** "CourtPulse_123456.png" or "CourtPulse_123456 (1).png" -> "123456". */
    fun codeOf(name: String): String? =
        name.takeIf { it.startsWith(RECEIPT_PREFIX) && it.endsWith(".png") }
            ?.removePrefix(RECEIPT_PREFIX)?.substringBefore('.')?.substringBefore(' ')?.takeIf { it.isNotBlank() }
}

sealed interface ReadResult {
    data class Text(val text: String, val sha256: String) : ReadResult
    /** Deleted (or never existed). */
    data object Missing : ReadResult
    /** Bigger than allowed: not loaded at all. */
    data object TooBig : ReadResult
    /** Exists but can't be opened right now (no access, I/O error). */
    data object Unreadable : ReadResult
}

/**
 * Safe access to the app's files in shared storage. NOTHING here throws: every failure (deleted file,
 * stale MediaStore row, revoked access, full disk, odd content) is returned as null / [ReadResult], so a
 * file the user deleted or edited by hand can never crash the app.
 */
interface SharedStorage {
    /** true when this Android version needs the old storage permission for [kind] and it isn't granted yet. */
    fun needsPermission(kind: SharedKind): Boolean

    /** Saves a PNG to Download/CourtPulse. null = failed (nothing half-written is left behind). */
    suspend fun saveImage(displayName: String, png: ByteArray, bookingCode: String?): TrackedFile?

    /** Overwrites [target] when it still exists and is ours, else creates Documents/CourtPulse/courtpulse_data.json. */
    suspend fun writeData(target: TrackedFile?, text: String): TrackedFile?

    /** What the system reports about the file now; null = gone or not reachable. */
    suspend fun meta(uri: String): FileMeta?

    suspend fun readText(uri: String, maxBytes: Int): ReadResult

    /** The app's own files still in shared storage (used to rebuild the internal index after "Clear data"). */
    suspend fun findOwn(kind: SharedKind): List<TrackedFile>

    /** Deletes IS_PENDING rows left by a save that was killed half-way. Returns how many. */
    suspend fun deletePendingLeftovers(): Int

    /** A data file picked by the user in the system picker (after a reinstall): keeps access to it. */
    suspend fun adoptPicked(uri: String): TrackedFile?

    companion object {
        /** Only Android 10 and older (maxSdkVersion=29 in the manifest). */
        const val LEGACY_PERMISSION = Manifest.permission.WRITE_EXTERNAL_STORAGE
    }
}

@Singleton
class AndroidSharedStorage @Inject constructor(@ApplicationContext private val context: Context) : SharedStorage {
    private val resolver: ContentResolver get() = context.contentResolver

    /**
     * Images: MediaStore from Android 10. Data file: MediaStore from Android 11; Android 10 can't add a non-media
     * file to Documents through MediaStore, so it (and Android 8-9 for both kinds) uses the legacy file path.
     */
    private fun usesMediaStore(kind: SharedKind): Boolean = when (kind) {
        SharedKind.RECEIPT_IMAGE -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        SharedKind.DATA_FILE -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }

    override fun needsPermission(kind: SharedKind): Boolean =
        !usesMediaStore(kind) &&
            ContextCompat.checkSelfPermission(context, SharedStorage.LEGACY_PERMISSION) != PackageManager.PERMISSION_GRANTED

    override suspend fun saveImage(displayName: String, png: ByteArray, bookingCode: String?): TrackedFile? = io {
        val uri = if (usesMediaStore(SharedKind.RECEIPT_IMAGE)) {
            insert(downloads(), displayName, SharedPaths.IMAGE_MIME, SharedPaths.IMAGES_FOLDER, png)
        } else {
            writeLegacy(SharedPaths.IMAGES_FOLDER, displayName, png, replace = false)
        }
        uri?.let { tracked(SharedKind.RECEIPT_IMAGE, it, SharedPaths.IMAGES_FOLDER, displayName, png.size, null, bookingCode) }
    }

    override suspend fun writeData(target: TrackedFile?, text: String): TrackedFile? = io {
        val bytes = text.toByteArray(Charsets.UTF_8)
        // Only overwrite a file that still exists and that we can still reach.
        val existing = target?.let { Uri.parse(it.uri) }?.takeIf { metaOf(it) != null }
        val uri = when {
            existing != null -> existing.takeIf { overwrite(it, bytes) }
            usesMediaStore(SharedKind.DATA_FILE) ->
                insert(files(), SharedPaths.DATA_FILE_NAME, SharedPaths.DATA_MIME, SharedPaths.DATA_FOLDER, bytes)
            else -> writeLegacy(SharedPaths.DATA_FOLDER, SharedPaths.DATA_FILE_NAME, bytes, replace = true)
        } ?: return@io null
        val folder = target?.takeIf { existing != null }?.folder ?: SharedPaths.DATA_FOLDER
        tracked(SharedKind.DATA_FILE, uri, folder, SharedPaths.DATA_FILE_NAME, bytes.size, sha256(bytes), null)
    }

    override suspend fun meta(uri: String): FileMeta? = io { metaOf(Uri.parse(uri)) }

    override suspend fun readText(uri: String, maxBytes: Int): ReadResult = io {
        try {
            val u = Uri.parse(uri)
            val input: InputStream = if (u.scheme == ContentResolver.SCHEME_FILE) {
                FileInputStream(File(u.path ?: return@io ReadResult.Missing))
            } else {
                resolver.openInputStream(u) ?: return@io ReadResult.Missing
            }
            input.use { ins ->
                // Bounded read: a huge or binary file put there by hand is never loaded whole.
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    if (out.size() + n > maxBytes) return@io ReadResult.TooBig
                    out.write(buf, 0, n)
                }
                val bytes = out.toByteArray()
                ReadResult.Text(String(bytes, Charsets.UTF_8), sha256(bytes))
            }
        } catch (_: FileNotFoundException) {
            ReadResult.Missing
        } catch (_: Exception) {
            ReadResult.Unreadable
        }
    }

    override suspend fun findOwn(kind: SharedKind): List<TrackedFile> = io {
        try {
            if (usesMediaStore(kind)) findInMediaStore(kind) else findLegacy(kind)
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun deletePendingLeftovers(): Int = io {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@io 0
        SharedKind.entries.filter { usesMediaStore(it) }.sumOf { kind -> runCatching { deletePending(kind) }.getOrDefault(0) }
    }

    override suspend fun adoptPicked(uri: String): TrackedFile? = io {
        val u = Uri.parse(uri)
        val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        // Keep access after a restart; read-only if the provider doesn't give write access.
        runCatching { resolver.takePersistableUriPermission(u, readWrite) }
            .recoverCatching { resolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val m = metaOf(u) ?: return@io null
        // The picker doesn't tell the folder: shown by name only.
        TrackedFile(SharedKind.DATA_FILE, uri, m.name, "", m.size, m.modifiedMs)
    }

    // ───────────────────────── MediaStore (Android 10+) ─────────────────────────

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun downloads(): Uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun files(): Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun collectionOf(kind: SharedKind): Pair<Uri, String> = when (kind) {
        SharedKind.RECEIPT_IMAGE -> downloads() to SharedPaths.IMAGES_FOLDER
        SharedKind.DATA_FILE -> files() to SharedPaths.DATA_FOLDER
    }

    /** Insert as IS_PENDING=1, write, then publish (IS_PENDING=0). Any failure deletes the half-written row. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun insert(collection: Uri, name: String, mime: String, folder: String, bytes: ByteArray): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(collection, values)
        } catch (_: Exception) {
            null
        } ?: return null
        return try {
            val out = resolver.openOutputStream(uri, "w") ?: throw FileNotFoundException(uri.toString())
            out.use { it.write(bytes) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            uri
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun findInMediaStore(kind: SharedKind): List<TrackedFile> {
        val (collection, folder) = collectionOf(kind)
        val projection = arrayOf(
            BaseColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_MODIFIED,
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val pattern = if (kind == SharedKind.RECEIPT_IMAGE) "CourtPulse_%.png" else "courtpulse_data%.json"
        val found = mutableListOf<TrackedFile>()
        // Without extra permissions MediaStore only returns the files this app created: exactly what we want.
        resolver.query(collection, projection, selection, arrayOf("$folder/", pattern), "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                val uri = ContentUris.withAppendedId(collection, c.getLong(0))
                found += TrackedFile(kind, uri.toString(), name, folder, c.getLong(2), c.getLong(3) * 1000, null, SharedPaths.codeOf(name))
            }
        }
        return found
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun deletePending(kind: SharedKind): Int {
        val (collection, folder) = collectionOf(kind)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.IS_PENDING} = 1"
        val args = arrayOf("$folder/")
        val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val query = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
            }
            resolver.query(collection, arrayOf(BaseColumns._ID), query, null)
        } else {
            resolver.query(includePending(collection), arrayOf(BaseColumns._ID), selection, args, null)
        }
        val ids = mutableListOf<Long>()
        cursor?.use { while (it.moveToNext()) ids += it.getLong(0) }
        return ids.count { id ->
            runCatching { resolver.delete(ContentUris.withAppendedId(collection, id), null, null) > 0 }.getOrDefault(false)
        }
    }

    @Suppress("DEPRECATION")
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun includePending(uri: Uri): Uri = MediaStore.setIncludePending(uri)

    // ───────────────────────── Metadata (MediaStore, picked documents, legacy files) ─────────────────────────

    private fun metaOf(uri: Uri): FileMeta? {
        return try {
            if (uri.scheme == ContentResolver.SCHEME_FILE) {
                val f = File(uri.path ?: return null)
                if (f.isFile && f.canRead()) FileMeta(f.name, f.length(), f.lastModified()) else null
            } else {
                val m = query(uri)?.use { c -> if (c.moveToFirst()) readMeta(c) else null } ?: return null
                // A MediaStore row can outlive its file (deleted with a raw file tool): check it still opens.
                if (!m.pending && !canOpen(uri)) null else m
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Pending rows are hidden by default; include them so an interrupted save reads as PENDING, not MISSING. */
    private fun query(uri: Uri): Cursor? {
        val isMedia = uri.authority == MediaStore.AUTHORITY
        return when {
            isMedia && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                resolver.query(uri, null, Bundle().apply { putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE) }, null)
            isMedia && Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> resolver.query(includePending(uri), null, null, null, null)
            else -> resolver.query(uri, null, null, null, null)
        }
    }

    private fun readMeta(c: Cursor): FileMeta? {
        val name = c.str(OpenableColumns.DISPLAY_NAME) ?: return null
        val size = c.lng(OpenableColumns.SIZE) ?: 0L
        // Picked documents report ms; MediaStore reports seconds.
        val modified = c.lng(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            ?: c.lng(MediaStore.MediaColumns.DATE_MODIFIED)?.let { it * 1000 }
            ?: 0L
        val pending = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && c.lng(MediaStore.MediaColumns.IS_PENDING) == 1L
        return FileMeta(name, size, modified, pending)
    }

    private fun Cursor.str(column: String): String? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }

    private fun Cursor.lng(column: String): Long? = getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }

    private fun canOpen(uri: Uri): Boolean = try {
        resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    // ───────────────────────── Writing ─────────────────────────

    private fun overwrite(uri: Uri, bytes: ByteArray): Boolean {
        return try {
            if (uri.scheme == ContentResolver.SCHEME_FILE) {
                writeAtomically(File(uri.path ?: return false), bytes)
            } else {
                // "wt" = truncate first (plain "w" doesn't truncate on some Android 10 builds).
                val out = resolver.openOutputStream(uri, "wt") ?: return false
                out.use { it.write(bytes) }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Android 9 and older (and the data file on Android 10): plain files, needs WRITE_EXTERNAL_STORAGE. */
    @Suppress("DEPRECATION")
    private fun writeLegacy(folder: String, name: String, bytes: ByteArray, replace: Boolean): Uri? {
        return try {
            val dir = File(Environment.getExternalStorageDirectory(), folder)
            if (!dir.isDirectory && !dir.mkdirs()) return null
            val target = if (replace) File(dir, name) else freeName(dir, name)
            writeAtomically(target, bytes)
            MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
            Uri.fromFile(target)
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun findLegacy(kind: SharedKind): List<TrackedFile> {
        val folder = if (kind == SharedKind.RECEIPT_IMAGE) SharedPaths.IMAGES_FOLDER else SharedPaths.DATA_FOLDER
        val files = File(Environment.getExternalStorageDirectory(), folder).listFiles() ?: return emptyList()
        return files
            .filter { f ->
                f.isFile && (if (kind == SharedKind.RECEIPT_IMAGE) SharedPaths.codeOf(f.name) != null else f.name == SharedPaths.DATA_FILE_NAME)
            }
            .sortedByDescending { it.lastModified() }
            .map { f -> TrackedFile(kind, Uri.fromFile(f).toString(), f.name, folder, f.length(), f.lastModified(), null, SharedPaths.codeOf(f.name)) }
    }

    /** Write to a temp file, then rename: a crash mid-write never leaves a half file under the real name. */
    private fun writeAtomically(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, ".${target.name}.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
    }

    private fun freeName(dir: File, name: String): File {
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        var file = File(dir, name)
        var n = 1
        while (file.exists()) {
            file = File(dir, if (ext.isEmpty()) "$base ($n)" else "$base ($n).$ext")
            n++
        }
        return file
    }

    private fun tracked(kind: SharedKind, uri: Uri, folder: String, fallbackName: String, byteCount: Int, sha: String?, code: String?): TrackedFile {
        val m = metaOf(uri)
        val name = m?.name ?: fallbackName
        return TrackedFile(
            kind, uri.toString(), name, folder, m?.size ?: byteCount.toLong(), m?.modifiedMs ?: System.currentTimeMillis(),
            sha, code ?: SharedPaths.codeOf(name),
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }
}
