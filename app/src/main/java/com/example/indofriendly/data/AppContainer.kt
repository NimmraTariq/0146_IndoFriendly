package com.example.indofriendly.data

import android.content.Context
import com.example.indofriendly.data.local.HistoryFileStorage
import com.example.indofriendly.data.local.SessionStore
import com.example.indofriendly.data.remote.ApiConfig
import com.example.indofriendly.data.remote.ApiService
import com.example.indofriendly.data.remote.AuthInterceptor
import com.example.indofriendly.data.remote.AuthRefreshApi
import com.example.indofriendly.data.remote.TokenAuthenticator
import com.example.indofriendly.data.repository.AiRepository
import com.example.indofriendly.data.repository.AuthRepository
import com.example.indofriendly.data.repository.GuideRepository
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Shared dependency container created once per app process.
 * Holds one SessionStore, one OkHttpClient, and one Retrofit ApiService (SRS 4.3).
 */
class AppContainer(context: Context) {

    val gson: Gson = Gson()
    val sessionStore: SessionStore = SessionStore(context.applicationContext)
    val historyFileStorage: HistoryFileStorage = HistoryFileStorage(context.applicationContext.filesDir)

    // BASIC level logs URL + status code only, never passwords or Bearer tokens (NFR-004)
    private val logger = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    // Plain client without Authenticator, used exclusively by TokenAuthenticator
    private val refreshClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(logger)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val refreshApi: AuthRefreshApi = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .client(refreshClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(AuthRefreshApi::class.java)

    // Main client: readTimeout is 40s so backend's 30s Gemini timeout returns 504 cleanly (FR-016, NFR-002)
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(sessionStore))
        .authenticator(TokenAuthenticator(sessionStore, refreshApi))
        .addInterceptor(logger)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)

    val authRepository: AuthRepository = AuthRepository(apiService, sessionStore, gson)
    val aiRepository: AiRepository = AiRepository(apiService, gson)
    val guideRepository: GuideRepository = GuideRepository(apiService, gson)
}