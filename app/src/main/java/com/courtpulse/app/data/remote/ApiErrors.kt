package com.courtpulse.app.data.remote

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns anything thrown by Retrofit/OkHttp into a [CpException] carrying an [ErrorCode].
 * The UI shows the Arabic/English text of that code (ErrorCode.messageRes in Common.kt);
 * the raw English server message is only kept in [CpException.detail] for debugging.
 *
 * The backend answers with its own English messages (see BookingService, SlotService, FieldService),
 * so a few cases are recognised by a keyword of that message. If the backend wording changes,
 * the case falls back to a generic code instead of crashing.
 */
@Singleton
class ApiErrors @Inject constructor(private val json: Json) {

    /** Runs [block]; every failure comes out as a [CpException]. Coroutine cancellation is never swallowed. */
    suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        throw map(e)
    }

    fun map(t: Throwable): CpException = when (t) {
        is CpException -> t
        is HttpException -> fromHttp(t)
        // Offline, DNS failure, timeout, TLS problem...
        is IOException -> CpException(ErrorCode.NETWORK)
        // The server answered 2xx but the body is not what the DTOs expect.
        is SerializationException, is IllegalArgumentException -> CpException(ErrorCode.UNEXPECTED_RESPONSE, t.message)
        else -> CpException(ErrorCode.UNKNOWN, t.message)
    }

    private fun fromHttp(e: HttpException): CpException {
        val body = runCatching {
            e.response()?.errorBody()?.string()?.let { json.decodeFromString<ErrorBodyDto>(it) }
        }.getOrNull()
        val message = body?.message.orEmpty()
        val lower = message.lowercase()
        val firstFieldError = body?.errors?.values?.firstOrNull()?.firstOrNull()

        val code = when (e.code()) {
            401 -> if ("invalid phone or password" in lower) ErrorCode.INVALID_CREDENTIALS else ErrorCode.UNAUTHORIZED
            403 -> if ("disabled" in lower) ErrorCode.ACCOUNT_DISABLED else ErrorCode.FORBIDDEN
            404 -> ErrorCode.NOT_FOUND
            409 -> conflict(lower)
            413 -> ErrorCode.PHOTO_TOO_LARGE // Vercel rejects big request bodies before Laravel sees them
            422 -> unprocessable(lower, body)
            429 -> if ("unpaid" in lower) ErrorCode.TOO_MANY_PENDING else ErrorCode.TOO_MANY_REQUESTS
            in 500..599 -> ErrorCode.SERVER_ERROR
            else -> ErrorCode.UNKNOWN
        }
        return CpException(code, firstFieldError ?: message.ifBlank { null })
    }

    /** 409: SlotUnavailableException (booking), "cannot be cancelled", "upcoming bookings" (delete field). */
    private fun conflict(lower: String): ErrorCode = when {
        "upcoming bookings" in lower -> ErrorCode.COURT_HAS_UPCOMING_BOOKINGS
        "already started" in lower -> ErrorCode.BOOKING_ALREADY_STARTED
        "cannot be cancelled" in lower -> ErrorCode.BOOKING_CANNOT_BE_CANCELLED
        "in the past" in lower -> ErrorCode.SLOT_PAST
        "just been booked" in lower || "not available" in lower -> ErrorCode.SLOT_TAKEN
        "closed" in lower || "working hours" in lower || "-minute slots" in lower || "end time" in lower -> ErrorCode.SLOT_CLOSED
        else -> ErrorCode.INVALID_STATE
    }

    /** 422: Laravel validation (`errors` map) or abort(422, ...) from FieldService (photo limit). */
    private fun unprocessable(lower: String, body: ErrorBodyDto?): ErrorCode {
        val errors = body?.errors.orEmpty()
        val phoneError = errors["phone"]?.firstOrNull()?.lowercase()
        return when {
            phoneError != null && "already been taken" in phoneError -> ErrorCode.PHONE_ALREADY_EXISTS
            "at most" in lower && "photos" in lower -> ErrorCode.PHOTOS_LIMIT
            else -> ErrorCode.VALIDATION
        }
    }
}