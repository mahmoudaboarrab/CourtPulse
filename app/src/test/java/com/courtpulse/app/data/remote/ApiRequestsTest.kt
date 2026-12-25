package com.courtpulse.app.data.remote

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.CourtEdit
import com.courtpulse.app.domain.ReminderScheduler
import com.courtpulse.app.domain.SignUpForm
import com.courtpulse.app.domain.User
import com.courtpulse.app.domain.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.LocalDate
import java.time.LocalTime

/** Every request that changes data is checked here against a local server: nothing reaches the real backend. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ApiRequestsTest {

    private val server = MockWebServer()
    private val json = NetworkModule.json()
    private val errors = ApiErrors(json)
    private val client = OkHttpClient()
    private lateinit var api: ApiService

    private val clock = object : AppClock {
        override fun now(): Long = 0L
    }

    private val reminders = object : ReminderScheduler {
        override fun schedule(booking: Booking) = Unit
        override fun cancel(bookingId: Long) = Unit
        override fun cancelAll() = Unit
    }

    private val auth = object : AuthRepository {
        override val currentUser: Flow<User?> = flowOf(User(1, "Owner", "01012345678", UserRole.OWNER))
        override suspend fun restoreSession(): User? = null
        override suspend fun signUp(form: SignUpForm): User = error("not used")
        override suspend fun signIn(phone: String, password: String, rememberMe: Boolean): User = error("not used")
        override suspend fun logout() = Unit
    }

    @Before
    fun setUp() {
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
            .build()
            .create(ApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun bookings() = RemoteBookingRepository(api, errors, clock, reminders)

    private fun owner() = RemoteOwnerRepository(
        ApplicationProvider.getApplicationContext<Context>(), api, errors, auth, clock, client,
    )

    private fun reply(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
    }

    private fun RecordedRequest.json(): JsonObject = json.parseToJsonElement(body.readUtf8()).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private fun expectError(code: ErrorCode, block: suspend () -> Unit) {
        try {
            runBlocking { block() }
            fail("Expected $code")
        } catch (e: CpException) {
            assertEquals(code, e.code)
        }
    }

    private fun bookingReply(status: String) =
        """{"data":{"id":5,"date":"2026-12-30","start_time":"20:00","end_time":"21:00","total_price":25000,"status":"$status"}}"""

    // ───────── Auth ─────────

    @Test
    fun register_sendsPhoneAndRole_withoutEmail() = runBlocking {
        reply("""{"data":{"user":{"id":1,"name":"Ali","phone":"01012345678","role":"owner"},"token":"t"}}""", 201)

        api.register(RegisterRequestDto("Ali", "01012345678", "12345678", ApiRoles.OWNER))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/auth/register", request.path)
        val body = request.json()
        assertEquals(setOf("name", "phone", "password", "role"), body.keys)
        assertEquals("owner", body.text("role"))
    }

    // ───────── Bookings ─────────

    @Test
    fun book_sendsDateAndTimes_andReadsPounds() = runBlocking {
        reply(bookingReply("pending"), 201)

        val booking = bookings().book(7, LocalDate.of(2026, 12, 30), LocalTime.of(20, 0), LocalTime.of(21, 0))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/bookings", request.path)
        val body = request.json()
        assertEquals("7", body.text("field_id"))
        assertEquals("2026-12-30", body.text("date"))
        assertEquals("20:00", body.text("start_time"))
        assertEquals("21:00", body.text("end_time"))
        assertEquals(250, booking.price)
    }

    @Test
    fun cancel_postsToTheBooking() = runBlocking {
        reply(bookingReply("cancelled"))

        val booking = bookings().cancel(5)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/bookings/5/cancel", request.path)
        assertEquals(BookingStatus.CANCELLED, booking.status)
    }

    // ───────── Owner ─────────

    @Test
    fun updateCourt_sendsPiasters_andKeepsUnchangedHours() = runBlocking {
        reply("""{"data":{"id":7,"name":"A","price_per_hour":30000}}""")

        owner().updateCourt(7, CourtEdit("A", mapsLink = "", pricePerHour = 300, openHour = null, closeHour = null))

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/owner/fields/7", request.path)
        val body = request.json()
        assertEquals("30000", body.text("price_per_hour"))
        assertNull(body["working_hours"])
        assertNull(body["latitude"])
    }

    @Test
    fun updateCourt_sendsChangedHoursForSevenDays() = runBlocking {
        reply("""{"data":{"id":7,"name":"A","price_per_hour":30000}}""")

        owner().updateCourt(7, CourtEdit("A", mapsLink = "", pricePerHour = 300, openHour = 8, closeHour = 23))

        val days = server.takeRequest().json().getValue("working_hours").jsonArray.map { it.jsonObject }
        assertEquals((0..6).map { it.toString() }, days.map { it.text("day_of_week") })
        assertTrue(days.all { it.text("open_time") == "08:00" && it.text("close_time") == "23:00" })
    }

    @Test
    fun deleteCourt_accepts204() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))

        owner().deleteCourt(7)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v1/owner/fields/7", request.path)
    }

    @Test
    fun uploadPhotos_usesTheArrayFieldName() = runBlocking {
        reply("""{"data":[]}""", 201)
        val part = MultipartBody.Part.createFormData("photos[]", "a.jpg", "x".toRequestBody("image/jpeg".toMediaType()))

        api.uploadPhotos(7, listOf(part))

        val request = server.takeRequest()
        assertEquals("/api/v1/owner/fields/7/photos", request.path)
        assertTrue(request.body.readUtf8().contains("name=\"photos[]\""))
    }

    // ───────── Errors ─────────

    @Test
    fun takenSlot_isReported() {
        reply("""{"message":"This time slot has just been booked."}""", 409)
        expectError(ErrorCode.SLOT_TAKEN) {
            bookings().book(7, LocalDate.of(2026, 12, 30), LocalTime.of(20, 0), LocalTime.of(21, 0))
        }
    }

    @Test
    fun usedPhone_isReported() {
        reply("""{"message":"Invalid.","errors":{"phone":["The phone has already been taken."]}}""", 422)
        expectError(ErrorCode.PHONE_ALREADY_EXISTS) {
            errors.call { api.register(RegisterRequestDto("Ali", "01012345678", "12345678", ApiRoles.PLAYER)) }
        }
    }

    @Test
    fun tooManyRequests_isReported() {
        reply("""{"message":"Too Many Attempts."}""", 429)
        expectError(ErrorCode.TOO_MANY_REQUESTS) {
            errors.call { api.login(LoginRequestDto("01012345678", "12345678")) }
        }
    }

    @Test
    fun forbiddenRole_isReported() {
        reply("""{"message":"You do not have permission to perform this action."}""", 403)
        expectError(ErrorCode.FORBIDDEN) { owner().deleteCourt(7) }
    }

    @Test
    fun lostConnection_isReported() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        expectError(ErrorCode.NETWORK) { errors.call { api.me() } }
    }
}
