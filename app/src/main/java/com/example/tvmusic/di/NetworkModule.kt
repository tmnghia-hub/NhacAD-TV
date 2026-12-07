package com.example.tvmusic.di

import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.remote.api.ArchiveOrgApi
import com.example.tvmusic.data.remote.api.AudiusApi
import com.example.tvmusic.data.remote.api.JamendoApi
import com.example.tvmusic.data.remote.api.RadioBrowserApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Converter
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideJsonConverterFactory(json: Json): Converter.Factory {
        return json.asConverterFactory("application/json".toMediaType())
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val userAgentInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "TvMusic/1.0 (AndroidTV; Kotlin)")
                .build()
            chain.proceed(request)
        }

        val builder = OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRadioBrowserApi(
        okHttpClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): RadioBrowserApi {
        return Retrofit.Builder()
            .baseUrl("https://de1.api.radio-browser.info/")
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(RadioBrowserApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAudiusApi(
        okHttpClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): AudiusApi {
        return Retrofit.Builder()
            .baseUrl("https://api.audius.co/")
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(AudiusApi::class.java)
    }

    @Provides
    @Singleton
    fun provideJamendoApi(
        okHttpClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): JamendoApi {
        return Retrofit.Builder()
            .baseUrl("https://api.jamendo.com/v3.0/")
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(JamendoApi::class.java)
    }

    @Provides
    @Singleton
    fun provideArchiveOrgApi(
        okHttpClient: OkHttpClient,
        converterFactory: Converter.Factory
    ): ArchiveOrgApi {
        return Retrofit.Builder()
            .baseUrl("https://archive.org/")
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(ArchiveOrgApi::class.java)
    }
}
