package com.courtpulse.app.data.remote

import com.courtpulse.app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * ignoreUnknownKeys → the backend may add fields without breaking the app.
     * explicitNulls = false → null properties are omitted, so a PATCH only carries what changed.
     * coerceInputValues → a null/unknown value for a non-null property falls back to its default.
     */
    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = false
    }

    @Provides
    @Singleton
    fun okHttp(tokens: TokenStore): OkHttpClient {
        val headers = Interceptor { chain ->
            val builder = chain.request().newBuilder()
                // Laravel only answers with JSON errors (instead of a redirect/HTML page) when asked to.
                .header("Accept", "application/json")
            val token = tokens.current()
            if (token != null) builder.header("Authorization", "Bearer $token")
            val response = chain.proceed(builder.build())
            // 401 with a token = expired/revoked session. A 401 from login (no token) is just "wrong password".
            if (response.code == 401 && token != null) tokens.invalidate()
            response
        }
        return OkHttpClient.Builder()
            .addInterceptor(headers)
            // No logging interceptor on purpose: request bodies contain passwords and tokens.
            // The backend runs on Vercel: the first request after idle time (cold start) can be slow.
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            // Photo uploads (up to 4 MB each) need a longer write window on mobile data.
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun retrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun apiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)
}