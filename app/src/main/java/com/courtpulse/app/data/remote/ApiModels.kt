package com.courtpulse.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * DTOs that mirror the Laravel backend JSON exactly
 * (https://github.com/Abdoalballat/mobile_app_backend).
 *
 * - Single resources and `success()` replies come wrapped in {"message"?, "data": ...}.
 * - Paged lists come as {"data": [...], "links": {...}, "meta": {"current_page", "last_page", ...}}.
 * - Errors come as {"message": "...", "errors": {"field": ["..."]}?}.
 * - Money is stored in piasters (1 EGP = 100). The mapping to EGP happens in the repositories only.
 *
 * The Json instance (NetworkModule) ignores unknown keys and omits null fields,
 * so a PATCH only sends what the app actually set.
 */

object ApiRoles {
    const val PLAYER = "player"
    const val OWNER = "owner"
}

object ApiBookingStatus {
    const val PENDING = "pending"
    const val CONFIRMED = "confirmed"
    const val CANCELLED = "cancelled"
    const val EXPIRED = "expired"
    const val COMPLETED = "completed"
}

// ───────────────────────── Envelopes ─────────────────────────

@Serializable
data class ApiEnvelope<T>(
    val message: String? = null,
    val data: T? = null,
)

@Serializable
data class ApiPage<T>(
    val data: List<T> = emptyList(),
    val meta: PageMetaDto? = null,
)

@Serializable
data class PageMetaDto(
    @SerialName("current_page") val currentPage: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
)

@Serializable
data class ErrorBodyDto(
    val message: String? = null,
    val errors: Map<String, List<String>>? = null,
)

// ───────────────────────── Auth ─────────────────────────

@Serializable
data class RegisterRequestDto(
    val name: String,
    val phone: String,
    val password: String,
    val role: String,
    val email: String? = null,
)

@Serializable
data class LoginRequestDto(
    val phone: String,
    val password: String,
)

@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val role: String,
)

@Serializable
data class AuthDataDto(
    val user: UserDto,
    val token: String,
)

// ───────────────────────── Fields ─────────────────────────

@Serializable
data class PhotoDto(
    val id: Long,
    val url: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("is_cover") val isCover: Boolean = false,
)

@Serializable
data class AreaDto(
    val id: Long,
    val name: String,
    val city: String? = null,
)

@Serializable
data class WorkingHourDto(
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("open_time") val openTime: String,
    @SerialName("close_time") val closeTime: String,
)

@Serializable
data class FieldDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    val address: String? = null,
    /** The owner's phone. The backend does not return it yet: the app hides it while it is null. */
    val phone: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("price_per_hour") val pricePerHour: Long = 0,
    @SerialName("slot_minutes") val slotMinutes: Int = 60,
    val status: String? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    val area: AreaDto? = null,
    @SerialName("cover_photo") val coverPhoto: PhotoDto? = null,
    val photos: List<PhotoDto>? = null,
    @SerialName("working_hours") val workingHours: List<WorkingHourDto>? = null,
)

/** Body for POST owner/fields (everything required) and PUT/PATCH owner/fields/{id} (send only what changed). */
@Serializable
data class SaveFieldRequestDto(
    @SerialName("area_id") val areaId: Long? = null,
    val name: String? = null,
    val description: String? = null,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("price_per_hour") val pricePerHour: Long? = null,
    @SerialName("working_hours") val workingHours: List<WorkingHourDto>? = null,
)

// ───────────────────────── Slots ─────────────────────────

@Serializable
data class SlotDto(
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val price: Long = 0,
    @SerialName("is_available") val isAvailable: Boolean = false,
)

@Serializable
data class SlotsDataDto(
    @SerialName("field_id") val fieldId: Long,
    val date: String,
    val slots: List<SlotDto> = emptyList(),
)

// ───────────────────────── Bookings ─────────────────────────

@Serializable
data class BookingRequestDto(
    @SerialName("field_id") val fieldId: Long,
    val date: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
)

@Serializable
data class BookingFieldDto(
    val id: Long,
    val name: String,
    val address: String? = null,
    val cover: String? = null,
)

@Serializable
data class BookingPlayerDto(
    val id: Long,
    val name: String,
    val phone: String? = null,
)

@Serializable
data class BookingDto(
    val id: Long,
    val date: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("total_price") val totalPrice: Long = 0,
    val status: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val field: BookingFieldDto? = null,
    /** Present only in GET owner/bookings. */
    val player: BookingPlayerDto? = null,
)
