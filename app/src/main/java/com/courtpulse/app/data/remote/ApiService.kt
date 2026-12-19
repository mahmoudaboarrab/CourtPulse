package com.courtpulse.app.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Every route that exists in routes/api.php of the backend (prefix api/v1).
 * Non-2xx replies throw retrofit2.HttpException; [ApiErrors] turns them into readable Arabic messages.
 * The Bearer token and the Accept: application/json header are added by an OkHttp interceptor (NetworkModule).
 */
interface ApiService {

    // ───────── Auth ─────────
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): ApiEnvelope<AuthDataDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): ApiEnvelope<AuthDataDto>

    @GET("auth/me")
    suspend fun me(): ApiEnvelope<UserDto>

    @POST("auth/logout")
    suspend fun logout(): ApiEnvelope<String>

    // ───────── Public: browse fields ─────────
    @GET("fields")
    suspend fun fields(
        @Query("q") query: String? = null,
        @Query("area_id") areaId: Long? = null,
        @Query("city_id") cityId: Long? = null,
        @Query("page") page: Int = 1,
    ): ApiPage<FieldDto>

    @GET("fields/{id}")
    suspend fun field(@Path("id") id: Long): ApiEnvelope<FieldDto>

    /** [date] = yyyy-MM-dd (today or later, otherwise the server answers 422). */
    @GET("fields/{id}/slots")
    suspend fun slots(
        @Path("id") id: Long,
        @Query("date") date: String,
    ): ApiEnvelope<SlotsDataDto>

    // ───────── Player ─────────
    @GET("bookings")
    suspend fun myBookings(
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
    ): ApiPage<BookingDto>

    @POST("bookings")
    suspend fun createBooking(@Body body: BookingRequestDto): ApiEnvelope<BookingDto>

    @GET("bookings/{id}")
    suspend fun booking(@Path("id") id: Long): ApiEnvelope<BookingDto>

    @POST("bookings/{id}/cancel")
    suspend fun cancelBooking(@Path("id") id: Long): ApiEnvelope<BookingDto>

    // ───────── Owner: fields ─────────
    @GET("owner/fields")
    suspend fun ownerFields(@Query("page") page: Int = 1): ApiPage<FieldDto>

    @POST("owner/fields")
    suspend fun createField(@Body body: SaveFieldRequestDto): ApiEnvelope<FieldDto>

    @GET("owner/fields/{id}")
    suspend fun ownerField(@Path("id") id: Long): ApiEnvelope<FieldDto>

    @PATCH("owner/fields/{id}")
    suspend fun updateField(
        @Path("id") id: Long,
        @Body body: SaveFieldRequestDto,
    ): ApiEnvelope<FieldDto>

    /** 204 No Content. 409 when the field still has upcoming bookings. */
    @DELETE("owner/fields/{id}")
    suspend fun deleteField(@Path("id") id: Long)

    // ───────── Owner: photos ─────────
    /** Each part must be named "photos[]" (Laravel array of files), max 5 MB each. */
    @Multipart
    @POST("owner/fields/{field}/photos")
    suspend fun uploadPhotos(
        @Path("field") fieldId: Long,
        @Part photos: List<MultipartBody.Part>,
    ): ApiEnvelope<List<PhotoDto>>

    @PATCH("owner/fields/{field}/photos/{photo}/cover")
    suspend fun setCover(
        @Path("field") fieldId: Long,
        @Path("photo") photoId: Long,
    ): ApiEnvelope<PhotoDto>

    @DELETE("owner/fields/{field}/photos/{photo}")
    suspend fun deletePhoto(
        @Path("field") fieldId: Long,
        @Path("photo") photoId: Long,
    )

    // ───────── Owner: bookings ─────────
    /** Without [status] the server returns only confirmed + completed bookings. */
    @GET("owner/bookings")
    suspend fun ownerBookings(
        @Query("date") date: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
    ): ApiPage<BookingDto>
}