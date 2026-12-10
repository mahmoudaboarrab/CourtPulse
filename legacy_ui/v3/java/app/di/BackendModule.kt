package com.courtpulse.app.di

import com.courtpulse.app.BuildConfig
import com.courtpulse.app.data.fake.FakeBackend
import com.courtpulse.app.data.remote.ApiService
import com.courtpulse.app.data.remote.RemoteBackend
import com.courtpulse.app.data.repository.AdminRepository
import com.courtpulse.app.data.repository.AuthRepository
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.data.repository.BookingRepository
import com.courtpulse.app.data.repository.CourtRepository
import com.courtpulse.app.data.repository.OwnerBookingRepository
import com.courtpulse.app.data.repository.OwnerFieldRepository
import com.courtpulse.app.data.repository.SlotRepository
import com.courtpulse.app.data.session.SessionManager
import com.courtpulse.app.util.DateTimeUtils
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton

/**
 * مفتاح التبديل الوحيد: BuildConfig.USE_FAKE_BACKEND
 *   true  → FakeBackend (بيانات وهمية جوه التطبيق)
 *   false → RemoteBackend (Retrofit على BuildConfig.API_BASE_URL)
 * كل Repository interface بيتربط بنفس الـ Backend.
 */
@Module
@InstallIn(SingletonComponent::class)
object BackendModule {

    /** Gson مشترك. createdAt/updatedAt بيقبلوا رقم (epoch millis) أو نص ISO 8601 (Africa/Cairo لو مفيش offset). */
    @Provides
    @Singleton
    fun provideGson(): Gson {
        val flexibleLong = JsonDeserializer { json, _, _ ->
            val p = json.asJsonPrimitive
            if (p.isNumber) {
                p.asLong
            } else {
                val s = p.asString.trim()
                s.toLongOrNull()
                    ?: runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }.getOrNull()
                    ?: runCatching { LocalDateTime.parse(s).atZone(DateTimeUtils.CAIRO).toInstant().toEpochMilli() }.getOrNull()
                    ?: 0L
            }
        }
        return GsonBuilder()
            .registerTypeAdapter(java.lang.Long.TYPE, flexibleLong)
            .registerTypeAdapter(java.lang.Long::class.java, flexibleLong)
            .create()
    }

    @Provides
    @Singleton
    fun provideOkHttp(session: SessionManager): OkHttpClient {
        val headers = Interceptor { chain ->
            val builder = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("X-Timezone", "Africa/Cairo")
            session.token?.let { builder.header("Authorization", "Bearer $it") }
            chain.proceed(builder.build())
        }
        return OkHttpClient.Builder()
            .addInterceptor(headers)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideApi(client: OkHttpClient, gson: Gson): ApiService =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideBackend(fake: Provider<FakeBackend>, remote: Provider<RemoteBackend>): Backend =
        if (BuildConfig.USE_FAKE_BACKEND) fake.get() else remote.get()

    @Provides fun auth(b: Backend): AuthRepository = b
    @Provides fun courts(b: Backend): CourtRepository = b
    @Provides fun slots(b: Backend): SlotRepository = b
    @Provides fun bookings(b: Backend): BookingRepository = b
    @Provides fun ownerFields(b: Backend): OwnerFieldRepository = b
    @Provides fun ownerBookings(b: Backend): OwnerBookingRepository = b
    @Provides fun admin(b: Backend): AdminRepository = b
}
