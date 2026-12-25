package com.courtpulse.app.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.AddCourtResult
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtEdit
import com.courtpulse.app.domain.CourtRules
import com.courtpulse.app.domain.NewCourtForm
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.parseLatLng
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/** Owner routes: owner/fields (+ photos) and owner/bookings. */
@Singleton
class RemoteOwnerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val errors: ApiErrors,
    private val auth: AuthRepository,
    private val clock: AppClock,
    client: OkHttpClient,
) : OwnerRepository {

    /**
     * Same client WITHOUT our interceptors: it's used to follow short Google Maps links,
     * and the login token must never be sent to another site.
     */
    private val plainClient: OkHttpClient = client.newBuilder().apply { interceptors().clear() }.build()

    // ───────────────────────── Courts ─────────────────────────

    /** The backend has no court phone: the court number is the owner's account phone. */
    private suspend fun ownerPhone(): String? = auth.currentUser.first()?.phone?.takeIf { it.isNotBlank() }

    override suspend fun myCourts(): List<Court> {
        val phone = ownerPhone()
        return errors.call {
            fetchAllPages { page -> api.ownerFields(page) }.map { it.toDomain(phone) }
        }
    }

    override suspend fun myCourt(courtId: Long): Court {
        val phone = ownerPhone()
        return errors.call {
            (api.ownerField(courtId).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)).toDomain(phone)
        }
    }

    override suspend fun addCourt(form: NewCourtForm): AddCourtResult {
        // Everything that can be checked locally is checked BEFORE the court exists on the server.
        if (form.courtName.isBlank() || form.address.isBlank()) throw CpException(ErrorCode.VALIDATION)
        if (!CourtRules.isValidPrice(form.pricePerHour) || !CourtRules.isValidHours(form.openHour, form.closeHour)) {
            throw CpException(ErrorCode.VALIDATION)
        }
        if (!CourtRules.isValidPhotoCount(form.photos.size)) throw CpException(ErrorCode.PHOTOS_LIMIT)
        val phone = ownerPhone()
        val (lat, lng) = coordinates(form.mapsLink)

        val created = errors.call {
            api.createField(
                SaveFieldRequestDto(
                    areaId = form.areaId,
                    name = form.courtName.trim(),
                    address = form.address.trim(),
                    latitude = lat,
                    longitude = lng,
                    pricePerHour = egpToPiasters(form.pricePerHour),
                    workingHours = weekHours(form.openHour, form.closeHour),
                ),
            ).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        }

        // The court exists now: a failed photo never creates it a second time, it is only counted.
        var failed = 0
        for (photo in form.photos) {
            try {
                uploadOne(created.id, photo)
            } catch (_: CpException) {
                failed++
            }
        }
        val court = try {
            myCourt(created.id)
        } catch (_: CpException) {
            created.toDomain(phone)
        }
        return AddCourtResult(court, failed)
    }

    override suspend fun updateCourt(courtId: Long, edit: CourtEdit): Court {
        if (edit.name.isBlank() || !CourtRules.isValidPrice(edit.pricePerHour)) throw CpException(ErrorCode.VALIDATION)
        val open = edit.openHour
        val close = edit.closeHour
        // Hours are only sent when the owner changed them: a court with different hours per day keeps them otherwise.
        val hours = if (open != null && close != null) {
            if (!CourtRules.isValidHours(open, close)) throw CpException(ErrorCode.VALIDATION)
            weekHours(open, close)
        } else null
        val coords = if (edit.mapsLink.isBlank()) null else coordinates(edit.mapsLink)
        val phone = ownerPhone()
        return errors.call {
            (
                api.updateField(
                    courtId,
                    SaveFieldRequestDto(
                        name = edit.name.trim(),
                        latitude = coords?.first,
                        longitude = coords?.second,
                        pricePerHour = egpToPiasters(edit.pricePerHour),
                        workingHours = hours,
                    ),
                ).data ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
                ).toDomain(phone)
        }
    }

    override suspend fun deleteCourt(courtId: Long) {
        errors.call { api.deleteField(courtId) }
    }

    // ───────────────────────── Photos ─────────────────────────

    override suspend fun addPhotos(courtId: Long, photos: List<String>) {
        if (photos.isEmpty()) return
        CourtRules.checkAddPhotos(myCourt(courtId).photos.size, photos.size)
        for (photo in photos) uploadOne(courtId, photo)
    }

    override suspend fun removePhoto(courtId: Long, photoId: Long) {
        CourtRules.checkRemovePhoto(myCourt(courtId).photos.size)
        errors.call { api.deletePhoto(courtId, photoId) }
    }

    override suspend fun setCoverPhoto(courtId: Long, photoId: Long) {
        errors.call { api.setCover(courtId, photoId) }
    }

    /** One image per request keeps every body small (the host rejects big uploads). */
    private suspend fun uploadOne(courtId: Long, uriText: String) {
        val part = preparePhoto(uriText)
        errors.call { api.uploadPhotos(courtId, listOf(part)) }
    }

    // ───────────────────────── Bookings ─────────────────────────

    override suspend fun courtBookings(courtId: Long): List<Booking> = errors.call {
        val now = clock.now()
        // Without a status the server returns confirmed + completed only: pending and cancelled are asked for explicitly.
        val statuses = listOf(null, ApiBookingStatus.PENDING, ApiBookingStatus.CANCELLED)
        val all = ArrayList<Booking>()
        for (status in statuses) {
            all += fetchAllPages { page -> api.ownerBookings(status = status, page = page) }.map { it.toDomain(now) }
        }
        all.filter { it.court.id == courtId }
            .distinctBy { it.id }
            .sortedByDescending { it.startAt }
    }

    // ───────────────────────── Helpers ─────────────────────────

    /** The same range for the 7 days (0 = Sunday ... 6 = Saturday), as "HH:mm" like the backend expects. */
    private fun weekHours(open: Int, close: Int): List<WorkingHourDto> =
        (0..6).map { WorkingHourDto(it, "%02d:00".format(open), "%02d:00".format(close)) }

    /**
     * The backend needs latitude/longitude. A full Google Maps link or "lat,lng" is read directly;
     * a short link (maps.app.goo.gl) is followed once to its final address and read from there.
     */
    private suspend fun coordinates(link: String): Pair<Double, Double> {
        pinOrLatLng(link)?.let { return it }
        val text = link.trim()
        val url = (if (text.startsWith("http")) text else "https://$text").toHttpUrlOrNull()
        if (url == null || !url.isHttps || url.host !in SHORT_LINK_HOSTS) throw CpException(ErrorCode.INVALID_MAPS_LINK)
        val finalUrl = try {
            withContext(Dispatchers.IO) {
                val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
                plainClient.newCall(request).execute().use { it.request.url.toString() }
            }
        } catch (_: IOException) {
            throw CpException(ErrorCode.NETWORK)
        }
        val decoded = runCatching { URLDecoder.decode(finalUrl, "UTF-8") }.getOrDefault(finalUrl)
        return pinOrLatLng(decoded) ?: throw CpException(ErrorCode.INVALID_MAPS_LINK)
    }

    /** The place pin (!3d!4d) wins over the first "lat,lng" pair, which in long links is only the map centre (@...). */
    private fun pinOrLatLng(text: String): Pair<Double, Double>? =
        DATA_COORDS.find(text)?.let { it.groupValues[1].toDouble() to it.groupValues[2].toDouble() }
            ?: parseLatLng(text)

    /**
     * Reads the picked image, fixes its rotation, shrinks it to at most 1600 px and encodes a JPEG under ~3.5 MB.
     * The host (Vercel) refuses request bodies around 4.5 MB, so the original file is never sent as is.
     */
    private suspend fun preparePhoto(uriText: String): MultipartBody.Part = withContext(Dispatchers.IO) {
        // A deleted file, a revoked permission or a huge image must end as a message, never as a crash.
        try {
            compressPhoto(uriText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: CpException) {
            throw e
        } catch (e: Exception) {
            throw CpException(ErrorCode.VALIDATION, e.message)
        } catch (e: OutOfMemoryError) {
            throw CpException(ErrorCode.PHOTO_TOO_LARGE, e.message)
        }
    }

    private fun compressPhoto(uriText: String): MultipartBody.Part {
        val uri = Uri.parse(uriText)
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        (resolver.openInputStream(uri) ?: throw CpException(ErrorCode.VALIDATION)).use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw CpException(ErrorCode.VALIDATION)

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = (resolver.openInputStream(uri) ?: throw CpException(ErrorCode.VALIDATION)).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw CpException(ErrorCode.VALIDATION)

        val degrees = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f

        var bitmap = decoded
        if (degrees != 0f) {
            bitmap = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(degrees) }, true)
            if (bitmap !== decoded) decoded.recycle()
        }

        var bytes = ByteArray(0)
        for (quality in intArrayOf(85, 70, 55, 40)) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            if (bytes.size <= MAX_BYTES) break
        }
        bitmap.recycle()
        if (bytes.size > MAX_BYTES) throw CpException(ErrorCode.PHOTO_TOO_LARGE)

        // The field name must be "photos[]" so Laravel reads it as the `photos` array.
        return MultipartBody.Part.createFormData(
            "photos[]",
            "photo_${System.nanoTime()}.jpg",
            bytes.toRequestBody("image/jpeg".toMediaType()),
        )
    }

    private companion object {
        const val MAX_SIDE = 1600
        const val MAX_BYTES = 3_500_000
        val SHORT_LINK_HOSTS = setOf("maps.app.goo.gl", "goo.gl")

        /** Google's "!3d<lat>!4d<lng>" form inside long place URLs. */
        val DATA_COORDS = Regex("!3d(-?\\d{1,2}\\.\\d+)!4d(-?\\d{1,3}\\.\\d+)")
    }
}
