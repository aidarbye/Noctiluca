package com.noctiluca.app.di

import android.content.Context
import com.noctiluca.app.BuildConfig
import com.noctiluca.app.data.local.db.NoctilucaDatabase
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.remote.AuthInterceptor
import com.noctiluca.app.data.remote.TokenProvider
import com.noctiluca.app.data.remote.api.NoaaSpaceWeatherApi
import com.noctiluca.app.data.remote.api.NoctilucaBackendApi
import com.noctiluca.app.data.remote.api.OpenMeteoApi
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.data.repository.ExpeditionRepository
import com.noctiluca.app.data.repository.SpaceWeatherRepository
import com.noctiluca.app.notification.NotificationHelper
import com.noctiluca.app.worker.WorkScheduler
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val contentType = "application/json".toMediaType()

    val tokenProvider = TokenProvider()
    val preferencesStore = UserPreferencesStore(appContext)
    val database = NoctilucaDatabase.build(appContext)
    val notificationHelper = NotificationHelper(appContext)
    val workScheduler = WorkScheduler(appContext)

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val externalOkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val backendOkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(tokenProvider))
        .addInterceptor(loggingInterceptor)
        .build()

    private val noaaApi: NoaaSpaceWeatherApi = Retrofit.Builder()
        .baseUrl(BuildConfig.NOAA_BASE_URL)
        .client(externalOkHttpClient)
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()
        .create(NoaaSpaceWeatherApi::class.java)

    private val openMeteoApi: OpenMeteoApi = Retrofit.Builder()
        .baseUrl(BuildConfig.OPEN_METEO_BASE_URL)
        .client(externalOkHttpClient)
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()
        .create(OpenMeteoApi::class.java)

    private val backendApi: NoctilucaBackendApi = Retrofit.Builder()
        .baseUrl(BuildConfig.BACKEND_BASE_URL)
        .client(backendOkHttpClient)
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()
        .create(NoctilucaBackendApi::class.java)

    val authRepository = AuthRepository(
        backendApi = backendApi,
        preferencesStore = preferencesStore,
        tokenProvider = tokenProvider
    )

    val spaceWeatherRepository = SpaceWeatherRepository(
        noaaApi = noaaApi,
        spaceWeatherDao = database.spaceWeatherDao()
    )

    val darkSkySiteRepository = DarkSkySiteRepository(
        backendApi = backendApi,
        openMeteoApi = openMeteoApi,
        siteDao = database.darkSkySiteDao(),
        preferencesStore = preferencesStore
    )

    val expeditionRepository = ExpeditionRepository(
        expeditionDao = database.expeditionDao(),
        backendApi = backendApi,
        preferencesStore = preferencesStore
    )
}
